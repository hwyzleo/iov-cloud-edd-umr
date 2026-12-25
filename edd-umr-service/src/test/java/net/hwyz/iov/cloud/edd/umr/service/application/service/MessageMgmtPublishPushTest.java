package net.hwyz.iov.cloud.edd.umr.service.application.service;

import net.hwyz.iov.cloud.edd.umr.service.domain.model.MessageDo;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.MessageInboxItemDo;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.service.DeepLinkValidator;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.MessageSource;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.MessageState;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.MessageTargetType;
import net.hwyz.iov.cloud.edd.umr.service.domain.repository.MessageRecipientRepository;
import net.hwyz.iov.cloud.edd.umr.service.domain.repository.MessageRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * MPT 消息发布可选推送单元测试（Mockito）。
 *
 * @author hwyz_leo
 */
@ExtendWith(MockitoExtension.class)
class MessageMgmtPublishPushTest {

    private static final Instant NOW = Instant.parse("2026-12-01T00:00:00Z");
    private static final Long MESSAGE_ID = 1L;
    private static final String CATEGORY = "VEHICLE";
    private static final String PUSH_TEMPLATE = "MESSAGE_CENTER_NOTIFY";

    @Mock
    private MessageRepository messageRepository;
    @Mock
    private MessageRecipientRepository messageRecipientRepository;
    @Mock
    private MessageContentComposer messageContentComposer;
    @Mock
    private PushAppService pushAppService;
    @Mock
    private DeepLinkValidator deepLinkValidator;

    private MessageMgmtAppService service;
    private MessagePushDispatcher dispatcher;

    @BeforeEach
    void setUp() {
        dispatcher = new MessagePushDispatcher(pushAppService, messageRecipientRepository);
        service = new MessageMgmtAppService(messageRepository, messageRecipientRepository,
                messageContentComposer, dispatcher, deepLinkValidator,
                Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    @DisplayName("LIST + 同时推送：发布逐账号触发推送并回填 push_record_id")
    void publishListTriggersPushAndBackfillsRecordId() {
        MessageDo message = message(MessageTargetType.LIST, List.of("acc-a", "acc-b"), true, PUSH_TEMPLATE);
        when(messageRepository.getById(MESSAGE_ID)).thenReturn(Optional.of(message));
        when(messageRepository.publish(eq(MESSAGE_ID), eq(1), eq(NOW), any(), eq("tester"))).thenReturn(true);
        when(pushAppService.pushMessageCenter("acc-a", MESSAGE_ID, CATEGORY, PUSH_TEMPLATE, NOW))
                .thenReturn(Optional.of(501L));
        when(pushAppService.pushMessageCenter("acc-b", MESSAGE_ID, CATEGORY, PUSH_TEMPLATE, NOW))
                .thenReturn(Optional.of(502L));
        when(messageRecipientRepository.findInboxItemByMessageId("acc-a", MESSAGE_ID, NOW))
                .thenReturn(Optional.of(MessageInboxItemDo.builder().id(101L).build()));
        when(messageRecipientRepository.findInboxItemByMessageId("acc-b", MESSAGE_ID, NOW))
                .thenReturn(Optional.of(MessageInboxItemDo.builder().id(102L).build()));

        assertEquals(1, service.publish(MESSAGE_ID, null, "tester"));

        verify(messageRecipientRepository).insertIgnoreBatch(any());
        verify(pushAppService).pushMessageCenter("acc-a", MESSAGE_ID, CATEGORY, PUSH_TEMPLATE, NOW);
        verify(pushAppService).pushMessageCenter("acc-b", MESSAGE_ID, CATEGORY, PUSH_TEMPLATE, NOW);
        verify(messageRecipientRepository).updatePushRecordId(101L, 501L);
        verify(messageRecipientRepository).updatePushRecordId(102L, 502L);
    }

    @Test
    @DisplayName("未开启同时推送：发布不调用推送")
    void publishWithoutPushFlagSkipsPush() {
        MessageDo message = message(MessageTargetType.LIST, List.of("acc-a"), false, null);
        when(messageRepository.getById(MESSAGE_ID)).thenReturn(Optional.of(message));
        when(messageRepository.publish(eq(MESSAGE_ID), eq(1), eq(NOW), any(), eq("tester"))).thenReturn(true);

        assertEquals(1, service.publish(MESSAGE_ID, null, "tester"));

        verifyNoInteractions(pushAppService);
        verify(messageRecipientRepository, never()).updatePushRecordId(any(), any());
    }

    @Test
    @DisplayName("targetType=ALL + 同时推送：发布成功并告警跳过推送")
    void publishAllTargetSkipsPush() {
        MessageDo message = message(MessageTargetType.ALL, null, true, PUSH_TEMPLATE);
        when(messageRepository.getById(MESSAGE_ID)).thenReturn(Optional.of(message));
        when(messageRepository.publish(eq(MESSAGE_ID), eq(1), eq(NOW), any(), eq("tester"))).thenReturn(true);

        assertEquals(1, service.publish(MESSAGE_ID, null, "tester"));

        verifyNoInteractions(pushAppService);
        verify(messageRecipientRepository, never()).insertIgnoreBatch(any());
    }

    @Test
    @DisplayName("开启推送但推送模板为空：防御性跳过推送")
    void publishWithBlankPushTemplateSkipsPush() {
        MessageDo message = message(MessageTargetType.LIST, List.of("acc-a"), true, "  ");
        when(messageRepository.getById(MESSAGE_ID)).thenReturn(Optional.of(message));
        when(messageRepository.publish(eq(MESSAGE_ID), eq(1), eq(NOW), any(), eq("tester"))).thenReturn(true);

        assertEquals(1, service.publish(MESSAGE_ID, null, "tester"));

        verifyNoInteractions(pushAppService);
    }

    @Test
    @DisplayName("单个账号推送异常：发布不回滚且其他账号继续推送")
    void pushFailureDoesNotAbortOtherAccounts() {
        MessageDo message = message(MessageTargetType.LIST, List.of("acc-a", "acc-b"), true, PUSH_TEMPLATE);
        when(messageRepository.getById(MESSAGE_ID)).thenReturn(Optional.of(message));
        when(messageRepository.publish(eq(MESSAGE_ID), eq(1), eq(NOW), any(), eq("tester"))).thenReturn(true);
        when(pushAppService.pushMessageCenter("acc-a", MESSAGE_ID, CATEGORY, PUSH_TEMPLATE, NOW))
                .thenThrow(new IllegalStateException("channel down"));
        when(pushAppService.pushMessageCenter("acc-b", MESSAGE_ID, CATEGORY, PUSH_TEMPLATE, NOW))
                .thenReturn(Optional.of(502L));
        when(messageRecipientRepository.findInboxItemByMessageId("acc-b", MESSAGE_ID, NOW))
                .thenReturn(Optional.of(MessageInboxItemDo.builder().id(102L).build()));

        assertDoesNotThrow(() -> assertEquals(1, service.publish(MESSAGE_ID, null, "tester")));

        verify(messageRepository).publish(eq(MESSAGE_ID), eq(1), eq(NOW), any(), eq("tester"));
        verify(pushAppService).pushMessageCenter("acc-a", MESSAGE_ID, CATEGORY, PUSH_TEMPLATE, NOW);
        verify(pushAppService).pushMessageCenter("acc-b", MESSAGE_ID, CATEGORY, PUSH_TEMPLATE, NOW);
        verify(messageRecipientRepository).updatePushRecordId(102L, 502L);
    }

    @Test
    @DisplayName("存在事务同步时推送延迟到 afterCommit 执行")
    void dispatchAfterCommitWaitsForCommit() {
        when(pushAppService.pushMessageCenter("acc-a", MESSAGE_ID, CATEGORY, PUSH_TEMPLATE, NOW))
                .thenReturn(Optional.empty());
        TransactionSynchronizationManager.initSynchronization();
        try {
            dispatcher.dispatchAfterCommit(MESSAGE_ID, CATEGORY, PUSH_TEMPLATE, List.of("acc-a"), NOW);
            verify(pushAppService, never()).pushMessageCenter(any(), any(), any(), any(), any());

            List<TransactionSynchronization> synchronizations = TransactionSynchronizationManager.getSynchronizations();
            assertEquals(1, synchronizations.size());
            synchronizations.forEach(TransactionSynchronization::afterCommit);

            verify(pushAppService).pushMessageCenter("acc-a", MESSAGE_ID, CATEGORY, PUSH_TEMPLATE, NOW);
        } finally {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    private MessageDo message(MessageTargetType targetType, List<String> accounts,
                              boolean pushEnabled, String pushTemplateCode) {
        return MessageDo.builder()
                .id(MESSAGE_ID)
                .categoryCode(CATEGORY)
                .title("标题")
                .content("正文")
                .templateCode("MC_REMOTE_OPERATION_RESULT")
                .source(MessageSource.MPT)
                .targetType(targetType)
                .targetAccountIds(accounts)
                .deepLink("iovapp://message/detail")
                .messageState(MessageState.DRAFT)
                .expireTime(NOW.plusSeconds(3600))
                .pushEnabled(pushEnabled)
                .pushTemplateCode(pushTemplateCode)
                .rowVersion(1)
                .rowValid(true)
                .build();
    }

}
