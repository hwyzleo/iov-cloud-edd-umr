package net.hwyz.iov.cloud.edd.umr.service.application.service;

import cn.hutool.core.util.StrUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.edd.umr.service.application.dto.cmd.MessageSendCmd;
import net.hwyz.iov.cloud.edd.umr.service.application.dto.result.MessageComposition;
import net.hwyz.iov.cloud.edd.umr.service.application.dto.result.MessageSendResult;
import net.hwyz.iov.cloud.edd.umr.service.domain.exception.UmrErrorCode;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.MessageDo;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.MessageRecipientDo;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.MessageSource;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.MessageState;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.MessageTargetType;
import net.hwyz.iov.cloud.edd.umr.service.domain.repository.MessageRecipientRepository;
import net.hwyz.iov.cloud.edd.umr.service.domain.repository.MessageRepository;
import net.hwyz.iov.cloud.edd.umr.service.infrastructure.config.MessageProperties;
import net.hwyz.iov.cloud.framework.common.exception.BusinessException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * 消息中心内部契约发送应用服务：模板渲染、账号幂等、可选推送。
 *
 * @author hwyz_leo
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MessageSendAppService {

    private final MessageRepository messageRepository;
    private final MessageRecipientRepository messageRecipientRepository;
    private final MessageContentComposer messageContentComposer;
    private final PushAppService pushAppService;
    private final MessageProperties messageProperties;
    private final Clock clock;

    /**
     * 按账号定向发送站内信（可选同时触发推送）。
     * <p>
     * 2xx 仅表示消息已受理；推送失败不回滚消息、不影响返回值。
     *
     * @param cmd 发送命令
     * @return 受理统计
     * @throws BusinessException 参数/业务规则校验失败（不落库、不调通道）
     */
    @Transactional(rollbackFor = Exception.class)
    public MessageSendResult send(MessageSendCmd cmd) {
        if (!messageProperties.isEnabled()) {
            throw invalid("消息中心未启用");
        }
        if (cmd == null) {
            throw invalid("请求不能为空");
        }
        messageContentComposer.validateBizKey(cmd.getBizKey());
        List<String> accountIds = messageContentComposer.normalizeAccountIds(cmd.getAccountIds(), true);
        MessageComposition composition = messageContentComposer.compose(cmd.getCategoryCode(),
                cmd.getTemplateCode(), cmd.getParams(), cmd.getDeepLink(), cmd.getBizParams(),
                cmd.isPushEnabled(), cmd.getPushTemplateCode());

        Instant now = clock.instant();
        int ttlDays = messageContentComposer.resolveTtlDays(null);
        MessageDo existing = StrUtil.isBlank(cmd.getBizKey()) ? null
                : messageRepository.getByBizKey(cmd.getBizKey(), cmd.getTemplateCode()).orElse(null);
        List<String> newAccounts = new ArrayList<>(accountIds.size());
        int skipped = 0;
        for (String accountId : accountIds) {
            if (existing != null && messageRecipientRepository
                    .existsByMessageIdAndAccountId(existing.getId(), accountId)) {
                skipped++;
                continue;
            }
            newAccounts.add(accountId);
        }
        if (newAccounts.isEmpty()) {
            return MessageSendResult.builder().acceptedCount(0).skippedCount(skipped).build();
        }
        MessageDo message = MessageDo.builder()
                .categoryCode(composition.getCategoryCode())
                .title(composition.getTitle())
                .content(composition.getContent())
                .templateCode(composition.getTemplateCode())
                .source(MessageSource.API)
                .targetType(MessageTargetType.LIST)
                .targetAccountIds(newAccounts)
                .deepLink(composition.getDeepLink())
                .bizParams(composition.getBizParams())
                .bizKey(cmd.getBizKey())
                .messageState(MessageState.PUBLISHED)
                .publishTime(now)
                .expireTime(now.plus(ttlDays, ChronoUnit.DAYS))
                .pushEnabled(composition.isPushEnabled())
                .pushTemplateCode(composition.getPushTemplateCode())
                .rowVersion(1)
                .rowValid(true)
                .createTime(now)
                .modifyTime(now)
                .build();
        Long messageId = messageRepository.insert(message);
        if (messageId == null) {
            throw invalid("消息落库失败");
        }
        List<MessageRecipientDo> recipients = new ArrayList<>(newAccounts.size());
        for (String accountId : newAccounts) {
            recipients.add(MessageRecipientDo.builder()
                    .messageId(messageId)
                    .accountId(accountId)
                    .rowVersion(1)
                    .rowValid(true)
                    .createTime(now)
                    .modifyTime(now)
                    .build());
        }
        messageRecipientRepository.insertIgnoreBatch(recipients);
        if (composition.isPushEnabled()) {
            deliverPush(messageId, composition, newAccounts, now);
        }
        return MessageSendResult.builder()
                .acceptedCount(newAccounts.size())
                .skippedCount(skipped)
                .build();
    }

    /**
     * 逐账号触发提醒推送；任何推送异常均内部消化，不影响消息落库与受理结果。
     */
    private void deliverPush(Long messageId, MessageComposition composition, List<String> accounts, Instant now) {
        for (String accountId : accounts) {
            try {
                Optional<Long> pushRecordId = pushAppService.pushMessageCenter(accountId, messageId,
                        composition.getCategoryCode(), composition.getPushTemplateCode(), now);
                pushRecordId.ifPresent(id -> messageRecipientRepository
                        .findInboxItemByMessageId(accountId, messageId, now)
                        .ifPresent(item -> messageRecipientRepository.updatePushRecordId(item.getId(), id)));
            } catch (Exception e) {
                log.warn("消息中心推送失败 messageId={} type={}", messageId, e.getClass().getSimpleName());
            }
        }
    }

    private static BusinessException invalid(String detail) {
        return new BusinessException(UmrErrorCode.INVALID_PARAM, detail);
    }

}
