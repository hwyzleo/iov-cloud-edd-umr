package net.hwyz.iov.cloud.edd.umr.service.application.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.edd.umr.service.domain.repository.MessageRecipientRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * 消息中心可选推送分发器：逐账号触发提醒推送并回填收件箱投递记录 id。
 * <p>
 * 推送失败仅告警，不影响消息落库；支持事务提交后触发，避免持有消息事务执行外部推送。
 *
 * @author hwyz_leo
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MessagePushDispatcher {

    private final PushAppService pushAppService;
    private final MessageRecipientRepository messageRecipientRepository;

    private PlatformTransactionManager transactionManager;

    /**
     * 可选注入事务管理器：事务提交后回调中通过独立新事务落库/回填。
     *
     * @param transactionManager 事务管理器
     */
    @Autowired(required = false)
    public void setTransactionManager(PlatformTransactionManager transactionManager) {
        this.transactionManager = transactionManager;
    }

    /**
     * 在当前线程逐账号触发推送；任何账号异常均内部消化。
     *
     * @param messageId        消息主键
     * @param categoryCode     分类代码
     * @param pushTemplateCode 推送模板代码（type=MP）
     * @param accountIds       目标账号列表
     * @param occurredAt       业务发生时间
     */
    public void dispatch(Long messageId, String categoryCode, String pushTemplateCode,
                         List<String> accountIds, Instant occurredAt) {
        if (accountIds == null || accountIds.isEmpty()) {
            return;
        }
        if (pushTemplateCode == null || pushTemplateCode.isBlank()) {
            log.warn("消息中心推送跳过 messageId={} reason=pushTemplateCodeBlank", messageId);
            return;
        }
        for (String accountId : accountIds) {
            dispatchAccount(messageId, categoryCode, pushTemplateCode, accountId, occurredAt);
        }
    }

    /**
     * 事务提交后逐账号触发推送；无事务同步（如普通单元测试）时退化为当前线程立即执行。
     *
     * @param messageId        消息主键
     * @param categoryCode     分类代码
     * @param pushTemplateCode 推送模板代码（type=MP）
     * @param accountIds       目标账号列表
     * @param occurredAt       业务发生时间
     */
    public void dispatchAfterCommit(Long messageId, String categoryCode, String pushTemplateCode,
                                    List<String> accountIds, Instant occurredAt) {
        if (accountIds == null || accountIds.isEmpty()) {
            return;
        }
        List<String> accountSnapshot = List.copyOf(accountIds);
        Runnable task = () -> dispatchPerAccountInNewTransaction(messageId, categoryCode,
                pushTemplateCode, accountSnapshot, occurredAt);
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    task.run();
                }
            });
        } else {
            dispatch(messageId, categoryCode, pushTemplateCode, accountSnapshot, occurredAt);
        }
    }

    private void dispatchPerAccountInNewTransaction(Long messageId, String categoryCode, String pushTemplateCode,
                                                    List<String> accountIds, Instant occurredAt) {
        if (transactionManager == null) {
            dispatch(messageId, categoryCode, pushTemplateCode, accountIds, occurredAt);
            return;
        }
        if (pushTemplateCode == null || pushTemplateCode.isBlank()) {
            log.warn("消息中心推送跳过 messageId={} reason=pushTemplateCodeBlank", messageId);
            return;
        }
        TransactionTemplate template = new TransactionTemplate(transactionManager);
        template.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        for (String accountId : accountIds) {
            try {
                template.executeWithoutResult(status -> dispatchAccount(messageId, categoryCode,
                        pushTemplateCode, accountId, occurredAt));
            } catch (Exception e) {
                log.warn("消息中心推送失败 messageId={} accountId={} type={}",
                        messageId, accountId, e.getClass().getSimpleName());
            }
        }
    }

    private void dispatchAccount(Long messageId, String categoryCode, String pushTemplateCode,
                                 String accountId, Instant occurredAt) {
        try {
            Optional<Long> pushRecordId = pushAppService.pushMessageCenter(accountId, messageId,
                    categoryCode, pushTemplateCode, occurredAt);
            pushRecordId.ifPresent(id -> messageRecipientRepository
                    .findInboxItemByMessageId(accountId, messageId, occurredAt)
                    .ifPresent(item -> messageRecipientRepository.updatePushRecordId(item.getId(), id)));
        } catch (Exception e) {
            log.warn("消息中心推送失败 messageId={} accountId={} type={}",
                    messageId, accountId, e.getClass().getSimpleName());
        }
    }

}
