package net.hwyz.iov.cloud.edd.umr.service.application.service;

import com.github.pagehelper.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.edd.umr.service.application.dto.cmd.MessageMgmtCmd;
import net.hwyz.iov.cloud.edd.umr.service.application.dto.result.MessageComposition;
import net.hwyz.iov.cloud.edd.umr.service.application.dto.result.MessageResult;
import net.hwyz.iov.cloud.edd.umr.service.domain.exception.UmrErrorCode;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.MessageDo;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.MessageRecipientDo;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.service.DeepLinkValidator;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.MessageSource;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.MessageState;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.MessageTargetType;
import net.hwyz.iov.cloud.edd.umr.service.domain.query.MessageQuery;
import net.hwyz.iov.cloud.edd.umr.service.domain.repository.MessageRecipientRepository;
import net.hwyz.iov.cloud.edd.umr.service.domain.repository.MessageRepository;
import net.hwyz.iov.cloud.framework.common.bean.PageResult;
import net.hwyz.iov.cloud.framework.common.exception.BusinessException;
import net.hwyz.iov.cloud.framework.common.exception.CommonErrorCode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

/**
 * MPT 消息管理应用服务：草稿编辑、发布、撤回与删除（状态机 DRAFT → PUBLISHED → REVOKED）。
 *
 * @author hwyz_leo
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MessageMgmtAppService {

    private final MessageRepository messageRepository;
    private final MessageRecipientRepository messageRecipientRepository;
    private final MessageContentComposer messageContentComposer;
    private final MessagePushDispatcher messagePushDispatcher;
    private final DeepLinkValidator deepLinkValidator;
    private final Clock clock;

    /**
     * 分页查询消息（数据库物理分页）。
     *
     * @param query 查询条件
     * @return 分页结果
     */
    public PageResult<MessageResult> page(MessageQuery query) {
        List<MessageDo> list = messageRepository.page(query);
        List<MessageResult> items = new ArrayList<>(list.size());
        for (MessageDo message : list) {
            items.add(toResult(message));
        }
        PageResult<MessageResult> result = new PageResult<>();
        result.setItems(items);
        if (list instanceof Page<?> page) {
            result.setTotal(page.getTotal());
            result.setPage(page.getPageNum());
            result.setSize(page.getPageSize());
        } else {
            result.setTotal(items.size());
            result.setPage(1);
            result.setSize(items.size());
        }
        return result;
    }

    /**
     * 消息详情（含草稿与撤回，不含逻辑删除）。
     *
     * @param id 主键
     * @return 消息
     */
    public MessageResult get(Long id) {
        return toResult(requireMessage(id));
    }

    /**
     * 新增消息（落为 DRAFT）。
     *
     * @param cmd 新增命令
     * @return 主键
     */
    @Transactional(rollbackFor = Exception.class)
    public Long create(MessageMgmtCmd cmd) {
        MessageComposition composition = compose(cmd);
        MessageTargetType targetType = parseTargetType(cmd.getTargetType());
        List<String> targetAccountIds = targetType == MessageTargetType.LIST
                ? messageContentComposer.normalizeAccountIds(cmd.getTargetAccountIds(), true) : null;
        int ttlDays = messageContentComposer.resolveTtlDays(cmd.getTtlDays());
        Instant now = clock.instant();
        MessageDo message = MessageDo.builder()
                .categoryCode(composition.getCategoryCode())
                .title(composition.getTitle())
                .content(composition.getContent())
                .templateCode(composition.getTemplateCode())
                .source(MessageSource.MPT)
                .targetType(targetType)
                .targetAccountIds(targetAccountIds)
                .deepLink(composition.getDeepLink())
                .bizParams(composition.getBizParams())
                .bizKey(cmd.getBizKey())
                .messageState(MessageState.DRAFT)
                .expireTime(now.plus(ttlDays, ChronoUnit.DAYS))
                .pushEnabled(composition.isPushEnabled())
                .pushTemplateCode(composition.getPushTemplateCode())
                .rowVersion(1)
                .rowValid(true)
                .createTime(now)
                .createBy(cmd.getOperator())
                .modifyTime(now)
                .modifyBy(cmd.getOperator())
                .build();
        Long id = messageRepository.insert(message);
        if (id == null) {
            throw invalid("消息新增失败");
        }
        return id;
    }

    /**
     * 修改草稿（row_version 乐观锁，仅 DRAFT）。
     *
     * @param cmd 修改命令
     * @return 影响行数
     */
    @Transactional(rollbackFor = Exception.class)
    public int update(MessageMgmtCmd cmd) {
        if (cmd == null || cmd.getId() == null || cmd.getRowVersion() == null) {
            throw invalid("修改消息必须提供 id 与 rowVersion");
        }
        MessageDo existing = requireMessage(cmd.getId());
        if (existing.getMessageState() != MessageState.DRAFT) {
            throw invalid("仅草稿可修改，当前状态: " + existing.getMessageState());
        }
        MessageComposition composition = compose(cmd);
        MessageTargetType targetType = parseTargetType(cmd.getTargetType());
        List<String> targetAccountIds = targetType == MessageTargetType.LIST
                ? messageContentComposer.normalizeAccountIds(cmd.getTargetAccountIds(), true) : null;
        int ttlDays = messageContentComposer.resolveTtlDays(cmd.getTtlDays());
        Instant now = clock.instant();
        existing.setCategoryCode(composition.getCategoryCode());
        existing.setTitle(composition.getTitle());
        existing.setContent(composition.getContent());
        existing.setTemplateCode(composition.getTemplateCode());
        existing.setTargetType(targetType);
        existing.setTargetAccountIds(targetAccountIds);
        existing.setDeepLink(composition.getDeepLink());
        existing.setBizParams(composition.getBizParams());
        existing.setBizKey(cmd.getBizKey());
        existing.setExpireTime(now.plus(ttlDays, ChronoUnit.DAYS));
        existing.setPushEnabled(composition.isPushEnabled());
        existing.setPushTemplateCode(composition.getPushTemplateCode());
        existing.setRowVersion(cmd.getRowVersion());
        existing.setModifyBy(cmd.getOperator());
        existing.setModifyTime(now);
        if (!messageRepository.updateDraft(existing)) {
            throw invalid("消息修改失败：版本冲突或状态非法");
        }
        return 1;
    }

    /**
     * 发布草稿（写 publishTime，expireTime = publishTime + 默认有效期）。
     *
     * @param id         主键
     * @param rowVersion 记录版本
     * @param operator   操作员
     * @return 影响行数
     */
    @Transactional(rollbackFor = Exception.class)
    public int publish(Long id, Integer rowVersion, String operator) {
        MessageDo existing = requireMessage(id);
        if (existing.getMessageState() != MessageState.DRAFT) {
            throw invalid("仅草稿可发布，当前状态: " + existing.getMessageState());
        }
        deepLinkValidator.validate(existing.getDeepLink());
        int expected = rowVersion == null ? existing.getRowVersion() : rowVersion;
        Instant now = clock.instant();
        int ttlDays = messageContentComposer.resolveTtlDays(null);
        if (!messageRepository.publish(id, expected, now, now.plus(ttlDays, ChronoUnit.DAYS), operator)) {
            throw invalid("消息发布失败：版本冲突或状态非法");
        }
        if (existing.getTargetType() == MessageTargetType.LIST && existing.getTargetAccountIds() != null) {
            List<MessageRecipientDo> recipients = new ArrayList<>(existing.getTargetAccountIds().size());
            for (String accountId : existing.getTargetAccountIds()) {
                recipients.add(MessageRecipientDo.builder()
                        .messageId(id)
                        .accountId(accountId)
                        .rowVersion(1)
                        .rowValid(true)
                        .createTime(now)
                        .modifyTime(now)
                        .build());
            }
            messageRecipientRepository.insertIgnoreBatch(recipients);
        }
        deliverPushIfEnabled(existing, id, now);
        return 1;
    }

    /**
     * 发布后按“同时推送”开关触发站内信推送。
     * <p>
     * targetType=ALL 暂无全量账号枚举，保持发布成功并告警跳过；推送异常不回滚发布。
     */
    private void deliverPushIfEnabled(MessageDo message, Long messageId, Instant now) {
        if (!message.isPushEnabled()) {
            return;
        }
        if (message.getTargetType() == MessageTargetType.ALL) {
            log.warn("MPT 消息发布跳过推送 messageId={} reason=targetTypeAllUnsupported", messageId);
            return;
        }
        if (message.getPushTemplateCode() == null || message.getPushTemplateCode().isBlank()) {
            log.warn("MPT 消息发布跳过推送 messageId={} reason=pushTemplateCodeBlank", messageId);
            return;
        }
        if (message.getTargetAccountIds() == null || message.getTargetAccountIds().isEmpty()) {
            log.warn("MPT 消息发布跳过推送 messageId={} reason=targetAccountIdsEmpty", messageId);
            return;
        }
        messagePushDispatcher.dispatchAfterCommit(messageId, message.getCategoryCode(),
                message.getPushTemplateCode(), message.getTargetAccountIds(), now);
    }

    /**
     * 撤回已发布消息（APP 立即不可见，已物化收件箱保留）。
     *
     * @param id         主键
     * @param rowVersion 记录版本
     * @param operator   操作员
     * @return 影响行数
     */
    @Transactional(rollbackFor = Exception.class)
    public int revoke(Long id, Integer rowVersion, String operator) {
        MessageDo existing = requireMessage(id);
        if (existing.getMessageState() != MessageState.PUBLISHED) {
            throw invalid("仅已发布消息可撤回，当前状态: " + existing.getMessageState());
        }
        int expected = rowVersion == null ? existing.getRowVersion() : rowVersion;
        if (!messageRepository.revoke(id, expected, clock.instant(), operator)) {
            throw invalid("消息撤回失败：版本冲突或状态非法");
        }
        return 1;
    }

    /**
     * 批量逻辑删除草稿（仅 DRAFT）。
     *
     * @param ids      主键数组
     * @param operator 操作员
     * @return 影响行数
     */
    @Transactional(rollbackFor = Exception.class)
    public int remove(Long[] ids, String operator) {
        if (ids == null || ids.length == 0) {
            throw invalid("删除消息必须提供 id");
        }
        List<Long> idList = List.of(ids);
        for (Long id : idList) {
            MessageDo message = requireMessage(id);
            if (message.getMessageState() != MessageState.DRAFT) {
                throw invalid("仅草稿可删除，消息[" + id + "]当前状态: " + message.getMessageState());
            }
        }
        return messageRepository.deleteDraftByIds(idList, operator);
    }

    private MessageComposition compose(MessageMgmtCmd cmd) {
        if (cmd == null) {
            throw invalid("请求不能为空");
        }
        messageContentComposer.validateBizKey(cmd.getBizKey());
        return messageContentComposer.compose(cmd.getCategoryCode(), cmd.getTemplateCode(), cmd.getParams(),
                cmd.getDeepLink(), cmd.getBizParams(), cmd.isPushEnabled(), cmd.getPushTemplateCode());
    }

    private MessageTargetType parseTargetType(String value) {
        MessageTargetType targetType = MessageTargetType.of(value);
        if (targetType == null) {
            throw invalid("targetType 仅接受 ALL 或 LIST");
        }
        return targetType;
    }

    private MessageDo requireMessage(Long id) {
        if (id == null || id <= 0) {
            throw invalid("id 非法: " + id);
        }
        return messageRepository.getById(id)
                .filter(item -> Boolean.TRUE.equals(item.getRowValid()))
                .orElseThrow(() -> new BusinessException(CommonErrorCode.RESOURCE_NOT_FOUND, "消息不存在"));
    }

    private MessageResult toResult(MessageDo message) {
        return MessageResult.builder()
                .id(message.getId())
                .categoryCode(message.getCategoryCode())
                .title(message.getTitle())
                .content(message.getContent())
                .templateCode(message.getTemplateCode())
                .source(message.getSource() == null ? null : message.getSource().name())
                .targetType(message.getTargetType() == null ? null : message.getTargetType().name())
                .targetAccountIds(message.getTargetAccountIds())
                .deepLink(message.getDeepLink())
                .bizParams(message.getBizParams())
                .bizKey(message.getBizKey())
                .state(message.getMessageState() == null ? null : message.getMessageState().name())
                .publishTime(message.getPublishTime())
                .revokeTime(message.getRevokeTime())
                .expireTime(message.getExpireTime())
                .pushEnabled(message.isPushEnabled())
                .pushTemplateCode(message.getPushTemplateCode())
                .rowVersion(message.getRowVersion())
                .rowValid(message.getRowValid())
                .createTime(message.getCreateTime())
                .createBy(message.getCreateBy())
                .modifyTime(message.getModifyTime())
                .modifyBy(message.getModifyBy())
                .build();
    }

    private static BusinessException invalid(String detail) {
        return new BusinessException(UmrErrorCode.INVALID_PARAM, detail);
    }

}
