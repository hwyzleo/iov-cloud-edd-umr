package net.hwyz.iov.cloud.edd.umr.service.application.service;

import cn.hutool.core.util.StrUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.edd.umr.service.application.dto.cmd.LegacyPushCmd;
import net.hwyz.iov.cloud.edd.umr.service.application.dto.cmd.NotificationPushCmd;
import net.hwyz.iov.cloud.edd.umr.service.domain.exception.UmrErrorCode;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.MpMsgTemplateDo;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.PushRecordDo;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.service.ControlledExtrasFactory;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.service.MsgConfigValidator;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.service.VinDeriver;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.MessageVo;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.NotificationVo;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.PushDispatchOutcome;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.PushEventState;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.PushFailReasons;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.PushOccurredAt;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.PushState;
import net.hwyz.iov.cloud.edd.umr.service.domain.repository.MpMsgTemplateRepository;
import net.hwyz.iov.cloud.edd.umr.service.domain.repository.PushRecordRepository;
import net.hwyz.iov.cloud.edd.umr.service.infrastructure.config.PushRecordProperties;
import net.hwyz.iov.cloud.framework.common.exception.BusinessException;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.Map;

/**
 * 推送应用服务：新入口冻结契约、旧入口兼容与重试编排。
 *
 * @author hwyz_leo
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PushAppService {

    /** 消息中心提醒事件类型（extras 仅 messageId/categoryCode） **/
    public static final String EVENT_MESSAGE_CENTER_NOTIFY = "MESSAGE_CENTER_NOTIFY";

    private final MpMsgTemplateRepository mpMsgTemplateRepository;
    private final PushRecordRepository pushRecordRepository;
    private final PushDispatchService pushDispatchService;
    private final ControlledExtrasFactory controlledExtrasFactory;
    private final VinDeriver vinDeriver;
    private final MsgConfigValidator msgConfigValidator;
    private final PushRecordProperties pushRecordProperties;
    private final Clock clock;

    /**
     * 新入口：受理远程操作结果并按账号级多设备投递。
     *
     * @param cmd 触达命令
     */
    public void pushNotification(NotificationPushCmd cmd) {
        validatePresence(cmd);
        PushOccurredAt occurredAt = PushOccurredAt.parse(cmd.getOccurredAt());
        PushEventState eventState = PushEventState.ofTerminal(cmd.getState());
        if (eventState == null) {
            throw invalid("state 非终态或未知: " + cmd.getState());
        }
        if (StrUtil.isNotBlank(cmd.getResidualTemplateCode())) {
            log.warn("TEMPLATE_CODE_IGNORED ignored={} derived={}",
                    cmd.getResidualTemplateCode(), eventState.templateCode());
        }
        if (cmd.getUnknownFields() != null && !cmd.getUnknownFields().isEmpty()) {
            throw invalid("请求包含未知字段: " + String.join(",", cmd.getUnknownFields().keySet()));
        }
        String templateCode = eventState.templateCode();
        MpMsgTemplateDo template = mpMsgTemplateRepository.getByCode(templateCode)
                .orElseThrow(() -> invalid("模板不存在或非法: " + templateCode));
        msgConfigValidator.validate(template.getMsgConfig(), template.getMsgTitle(), template.getMsgContent());

        Map<String, Object> extras = controlledExtrasFactory.build(cmd.getOperationId(), eventState, occurredAt);
        Instant now = clock.instant();
        int retentionDays = resolveRetentionDays();
        VinDeriver.VinDigest vinDigest = vinDeriver.derive(cmd.getVin());
        PushRecordDo record = PushRecordDo.builder()
                .operationId(cmd.getOperationId())
                .eventType(eventState.getEventType())
                .targetAccountId(cmd.getAccountId())
                .bizKey("")
                .templateCode(templateCode)
                .vinMasked(vinDigest == null ? null : vinDigest.getMasked())
                .vinHash(vinDigest == null ? null : vinDigest.getHash())
                .pushState(PushState.PENDING)
                .retryCount(0)
                .extrasDigest(controlledExtrasFactory.digest(extras))
                .extrasKeys(controlledExtrasFactory.keys(extras))
                .occurredAt(occurredAt.getInstant())
                .retentionDays(retentionDays)
                .expireTime(now.plus(retentionDays, ChronoUnit.DAYS))
                .createTime(now)
                .rowVersion(1)
                .rowValid(true)
                .build();
        if (!pushRecordRepository.insertIfAbsent(record)) {
            log.info("远程操作结果幂等命中 operationId={} eventType={} accountId={}",
                    cmd.getOperationId(), eventState.getEventType(), cmd.getAccountId());
            return;
        }
        deliverAndRecord(record, template, extras);
    }

    /**
     * 旧入口：保持路径/字段/void 响应；仅 bizKey+eventType 同时存在时启用记录与重试。
     *
     * @param cmd 旧推送命令
     */
    public void pushSingleMobile(LegacyPushCmd cmd) {
        boolean hasBizKey = StrUtil.isNotBlank(cmd.getBizKey());
        boolean hasEventType = StrUtil.isNotBlank(cmd.getEventType());
        if (hasBizKey != hasEventType) {
            log.warn("旧入口投递键不完整 bizKeyPresent={} eventTypePresent={}", hasBizKey, hasEventType);
        }
        boolean recordMode = hasBizKey && hasEventType;
        if (recordMode && (cmd.getBizKey().length() > 64 || cmd.getEventType().length() > 64
                || cmd.getMsgTemplateCode().length() > 50)) {
            log.warn("旧入口投递键超长，按基线行为处理 bizKeyLength={} eventTypeLength={} templateCodeLength={}",
                    cmd.getBizKey().length(), cmd.getEventType().length(), cmd.getMsgTemplateCode().length());
            recordMode = false;
        }
        MpMsgTemplateDo template = mpMsgTemplateRepository.getByCode(cmd.getMsgTemplateCode()).orElse(null);
        if (template == null) {
            log.warn("旧入口模板不存在或非法 code={}", cmd.getMsgTemplateCode());
            return;
        }
        if (template.getNotification() == null && template.getMessage() == null) {
            log.warn("旧入口模板无可投递内容 code={}", cmd.getMsgTemplateCode());
            return;
        }
        Map<String, Object> extras = whitelist(template.getMessage() == null ? null
                : template.getMessage().getExtras(), cmd.getExtras());
        NotificationVo notification = template.getNotification();
        MessageVo message = buildMessage(template, extras);
        if (!recordMode) {
            PushDispatchOutcome outcome = pushDispatchService.dispatch(cmd.getAccountId(), notification, message);
            log.info("旧入口基线投递完成 accountId={} code={} delivered={} attempted={} failReason={}",
                    cmd.getAccountId(), cmd.getMsgTemplateCode(), outcome.isDelivered(),
                    outcome.getAttempted(), outcome.getFailReason());
            return;
        }
        Instant now = clock.instant();
        int retentionDays = resolveRetentionDays();
        PushRecordDo record = PushRecordDo.builder()
                .operationId(cmd.getBizKey())
                .eventType(cmd.getEventType())
                .targetAccountId(cmd.getAccountId())
                .bizKey(cmd.getBizKey())
                .templateCode(cmd.getMsgTemplateCode())
                .pushState(PushState.PENDING)
                .retryCount(0)
                .extrasDigest(controlledExtrasFactory.digest(extras))
                .extrasKeys(controlledExtrasFactory.keys(extras))
                .retentionDays(retentionDays)
                .expireTime(now.plus(retentionDays, ChronoUnit.DAYS))
                .createTime(now)
                .rowVersion(1)
                .rowValid(true)
                .build();
        if (!pushRecordRepository.insertIfAbsent(record)) {
            log.info("旧入口投递幂等命中 bizKey={} eventType={} accountId={}",
                    cmd.getBizKey(), cmd.getEventType(), cmd.getAccountId());
            return;
        }
        deliverAndRecord(record, template, extras);
    }

    /**
     * 消息中心可选推送：复用冻结契约链路（CIAM 设备解析 → JPUSH → tb_push_record）。
     * <p>
     * 推送异常/失败不影响消息落库；operationId = MC:{messageId}:{accountId}。
     *
     * @param accountId        账号
     * @param messageId        消息主体 id
     * @param categoryCode     分类代码
     * @param pushTemplateCode 推送模板（type=MP）
     * @param occurredAt       业务发生时间（可空，默认当前时间）
     * @return 投递记录 id；幂等命中返回既有 id；operationId 超长等不可投递情况返回空
     */
    public java.util.Optional<Long> pushMessageCenter(String accountId, Long messageId, String categoryCode,
                                                      String pushTemplateCode, Instant occurredAt) {
        MpMsgTemplateDo template = mpMsgTemplateRepository.getByCode(pushTemplateCode)
                .orElseThrow(() -> invalid("推送模板不存在或非 MP: " + pushTemplateCode));
        msgConfigValidator.validate(template.getMsgConfig(), template.getMsgTitle(), template.getMsgContent());
        String operationId = "MC:" + messageId + ":" + accountId;
        if (operationId.length() > 64) {
            log.warn("消息中心推送 operationId 超长，跳过推送 messageId={}", messageId);
            return java.util.Optional.empty();
        }
        Map<String, Object> extras = controlledExtrasFactory.buildMessageCenter(messageId, categoryCode);
        Instant now = clock.instant();
        int retentionDays = resolveRetentionDays();
        PushRecordDo record = PushRecordDo.builder()
                .operationId(operationId)
                .eventType(EVENT_MESSAGE_CENTER_NOTIFY)
                .targetAccountId(accountId)
                .bizKey("")
                .templateCode(pushTemplateCode)
                .pushState(PushState.PENDING)
                .retryCount(0)
                .extrasDigest(controlledExtrasFactory.digest(extras))
                .extrasKeys(controlledExtrasFactory.keys(extras))
                .occurredAt(occurredAt == null ? now : occurredAt)
                .retentionDays(retentionDays)
                .expireTime(now.plus(retentionDays, ChronoUnit.DAYS))
                .createTime(now)
                .rowVersion(1)
                .rowValid(true)
                .build();
        if (!pushRecordRepository.insertIfAbsent(record)) {
            log.info("消息中心推送幂等命中 messageId={} accountId={}", messageId, accountId);
            return pushRecordRepository.getByIdempotentKey(operationId, EVENT_MESSAGE_CENTER_NOTIFY, accountId)
                    .map(PushRecordDo::getId);
        }
        deliverAndRecord(record, template, extras);
        return java.util.Optional.of(record.getId());
    }

    /**
     * 重试一条已抢占的 PENDING 记录。
     *
     * @param record 已 claim 的记录（retry_count 已递增）
     */
    public void retry(PushRecordDo record) {
        deliverAndRecord(record, clock.instant());
    }

    /**
     * 模板测试推送（不写正式记录、不自动重试）。
     *
     * @param template  模板
     * @param accountId 测试账号
     * @return 账号级投递结果
     */
    public PushDispatchOutcome testPush(MpMsgTemplateDo template, String accountId) {
        Map<String, Object> extras = template.getMessage() == null ? null : template.getMessage().getExtras();
        return pushDispatchService.dispatch(accountId, template.getNotification(), buildMessage(template, extras));
    }

    /**
     * 投递并落状态；推送链路异常内部消化，不向调用方抛运行时异常。
     */
    private void deliverAndRecord(PushRecordDo record, MpMsgTemplateDo template, Map<String, Object> extras) {
        Instant now = clock.instant();
        try {
            PushDispatchOutcome outcome = pushDispatchService.dispatch(record.getTargetAccountId(),
                    template.getNotification(), buildMessage(template, extras));
            handleOutcome(record, outcome, now);
        } catch (Exception e) {
            log.error("投递处理异常 id={} type={}", record.getId(), e.getClass().getSimpleName(), e);
            safeScheduleRetry(record, now);
        }
    }

    private void deliverAndRecord(PushRecordDo record, Instant now) {
        MpMsgTemplateDo template = mpMsgTemplateRepository.getByCode(record.getTemplateCode()).orElse(null);
        if (template == null) {
            pushRecordRepository.markFailed(record.getId(), record.getRowVersion(), null,
                    PushFailReasons.TEMPLATE_NOT_FOUND, now);
            log.warn("重试模板不存在 id={} code={}", record.getId(), record.getTemplateCode());
            return;
        }
        deliverAndRecord(record, template, retryExtras(record, template));
    }

    private void safeScheduleRetry(PushRecordDo record, Instant now) {
        try {
            if (record.getRetryCount() < pushRecordProperties.getRetry().getMaxAttempts()) {
                pushRecordRepository.scheduleRetry(record.getId(), record.getRowVersion(), record.getRetryCount(),
                        now.plus(backoff(record.getRetryCount())), "INTERNAL_ERROR", PushFailReasons.CHANNEL_ERROR);
            } else {
                pushRecordRepository.markFailed(record.getId(), record.getRowVersion(), "INTERNAL_ERROR",
                        PushFailReasons.RETRY_EXHAUSTED, now);
            }
        } catch (Exception e) {
            log.error("投递记录状态补偿失败 id={} type={}", record.getId(), e.getClass().getSimpleName());
        }
    }

    private void handleOutcome(PushRecordDo record, PushDispatchOutcome outcome, Instant now) {
        if (!outcome.isHasValidTarget()) {
            pushRecordRepository.markFailed(record.getId(), record.getRowVersion(), outcome.getExternalCode(),
                    PushFailReasons.NO_PUSH_TARGET, now);
            return;
        }
        if (outcome.isDelivered()) {
            pushRecordRepository.markSent(record.getId(), record.getRowVersion(), outcome.getExternalCode(),
                    outcome.getExternalMsgId(), now, now);
            return;
        }
        int maxAttempts = pushRecordProperties.getRetry().getMaxAttempts();
        if (outcome.isRetryable() && record.getRetryCount() < maxAttempts) {
            Duration backoff = backoff(record.getRetryCount());
            boolean scheduled = pushRecordRepository.scheduleRetry(record.getId(), record.getRowVersion(),
                    record.getRetryCount(), now.plus(backoff), outcome.getExternalCode(), outcome.getFailReason());
            if (!scheduled) {
                log.warn("投递记录重试安排 CAS 失败 id={} rowVersion={}", record.getId(), record.getRowVersion());
            }
            return;
        }
        String failReason = outcome.isRetryable()
                ? PushFailReasons.RETRY_EXHAUSTED
                : (outcome.getFailReason() == null ? PushFailReasons.CHANNEL_ERROR : outcome.getFailReason());
        pushRecordRepository.markFailed(record.getId(), record.getRowVersion(), outcome.getExternalCode(),
                failReason, now);
    }

    private Duration backoff(int retryCount) {
        var backoff = pushRecordProperties.getRetry().getBackoff();
        if (backoff == null || backoff.isEmpty()) {
            return Duration.ofSeconds(30);
        }
        int index = Math.min(retryCount, backoff.size() - 1);
        return backoff.get(index);
    }

    private int resolveRetentionDays() {
        int defaultDays = pushRecordProperties.getRetention().getDefaultDays();
        int maxDays = pushRecordProperties.getRetention().getMaxDays();
        int days = Math.max(defaultDays, 1);
        if (maxDays > 0) {
            days = Math.min(days, maxDays);
        }
        return days;
    }

    private Map<String, Object> retryExtras(PushRecordDo record, MpMsgTemplateDo template) {
        if (EVENT_MESSAGE_CENTER_NOTIFY.equals(record.getEventType())) {
            // 消息中心提醒模板 5 键集合不变，模板 extras 为空时按无 extras 重试
            return template.getMessage() == null ? null : template.getMessage().getExtras();
        }
        if (StrUtil.isNotBlank(record.getBizKey())) {
            return template.getMessage() == null ? null : template.getMessage().getExtras();
        }
        String suffix = record.getEventType() == null ? null
                : record.getEventType().replace("REMOTE_OPERATION_", "");
        PushEventState state = PushEventState.ofTerminal(suffix);
        if (state == null || record.getOccurredAt() == null) {
            return null;
        }
        return controlledExtrasFactory.build(record.getOperationId(), state,
                PushOccurredAt.fromInstant(record.getOccurredAt()));
    }

    private MessageVo buildMessage(MpMsgTemplateDo template, Map<String, Object> extras) {
        if (template.getMessage() == null) {
            return null;
        }
        return MessageVo.builder()
                .title(template.getMessage().getTitle())
                .msgContent(template.getMessage().getMsgContent())
                .extras(extras)
                .build();
    }

    /**
     * 旧入口白名单替换：仅模板已声明键可下发，未声明键静默丢弃。
     */
    private Map<String, Object> whitelist(Map<String, Object> extrasTemplate, Map<String, Object> extrasValue) {
        if (extrasTemplate == null || extrasValue == null) {
            return null;
        }
        Map<String, Object> newExtras = new HashMap<>();
        for (String key : extrasTemplate.keySet()) {
            if (extrasValue.containsKey(key)) {
                newExtras.put(key, extrasValue.get(key));
            }
        }
        return newExtras.isEmpty() ? null : newExtras;
    }

    private void validatePresence(NotificationPushCmd cmd) {
        if (StrUtil.isBlank(cmd.getOperationId())) {
            throw invalid("operationId 缺失");
        }
        if (cmd.getOperationId().length() > 64) {
            throw invalid("operationId 长度不能超过 64");
        }
        if (StrUtil.isBlank(cmd.getAccountId())) {
            throw invalid("accountId 缺失");
        }
        if (cmd.getAccountId().length() > 64) {
            throw invalid("accountId 长度不能超过 64");
        }
        if (StrUtil.isBlank(cmd.getState())) {
            throw invalid("state 缺失");
        }
        if (StrUtil.isBlank(cmd.getOccurredAt())) {
            throw invalid("occurredAt 缺失");
        }
    }

    private static BusinessException invalid(String detail) {
        return new BusinessException(UmrErrorCode.INVALID_PARAM, detail);
    }

}
