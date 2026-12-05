package net.hwyz.iov.cloud.edd.umr.service.application.service;

import net.hwyz.iov.cloud.edd.umr.service.BaseTest;
import net.hwyz.iov.cloud.edd.umr.service.application.dto.cmd.MessageSendCmd;
import net.hwyz.iov.cloud.edd.umr.service.application.dto.result.MessageSendResult;
import net.hwyz.iov.cloud.edd.umr.service.domain.gateway.ExDeviceService;
import net.hwyz.iov.cloud.edd.umr.service.domain.gateway.ExMpPushService;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.MessageCategoryDo;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.MessageDo;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.PushRecordDo;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.MessageState;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.PushDeliveryResult;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.PushState;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.PushTarget;
import net.hwyz.iov.cloud.edd.umr.service.domain.repository.MessageCategoryRepository;
import net.hwyz.iov.cloud.edd.umr.service.domain.repository.MessageRecipientRepository;
import net.hwyz.iov.cloud.edd.umr.service.domain.repository.MessageRepository;
import net.hwyz.iov.cloud.edd.umr.service.domain.repository.PushRecordRepository;
import net.hwyz.iov.cloud.framework.common.exception.BusinessException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 消息中心内部契约发送集成测试（CIAM/极光 Mock）。
 *
 * @author hwyz_leo
 */
class MessageSendAppServiceTest extends BaseTest {

    private static final String MC_TEMPLATE = "MC_REMOTE_OPERATION_RESULT";
    private static final String PUSH_TEMPLATE = "MESSAGE_CENTER_NOTIFY";

    @Autowired
    private MessageSendAppService messageSendAppService;
    @Autowired
    private MessageCategoryRepository messageCategoryRepository;
    @Autowired
    private MessageRepository messageRepository;
    @Autowired
    private MessageRecipientRepository messageRecipientRepository;
    @Autowired
    private PushRecordRepository pushRecordRepository;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    @MockBean
    private ExDeviceService exDeviceService;
    @MockBean
    private ExMpPushService exMpPushService;

    @Test
    @DisplayName("TC-004-01/03：定向发送 N 账号、渲染、可选推送与 bizKey 幂等")
    void sendAndIdempotent() {
        String categoryCode = createCategory();
        String accountA = "acc-" + UUID.randomUUID();
        String accountB = "acc-" + UUID.randomUUID();
        String bizKey = "BIZ-" + UUID.randomUUID();
        when(exDeviceService.getPushTargets(accountA)).thenReturn(List.of(target()));
        when(exDeviceService.getPushTargets(accountB)).thenReturn(List.of(target()));
        when(exMpPushService.push(any(), any(), any())).thenReturn(PushDeliveryResult.success("200", "msg-1"));

        MessageSendResult result = messageSendAppService.send(cmd(categoryCode, bizKey,
                List.of(accountA, accountB), Map.of("operationName", "远程锁车", "state", "SUCCEEDED",
                        "occurredAt", "2026-12-02T08:00:00Z"), true));
        assertEquals(2, result.getAcceptedCount());
        assertEquals(0, result.getSkippedCount());

        MessageDo message = messageRepository.getByBizKey(bizKey, MC_TEMPLATE).orElseThrow();
        assertEquals(MessageState.PUBLISHED, message.getMessageState());
        assertEquals("远程操作结果通知", message.getTitle());
        assertTrue(message.getContent().contains("远程锁车"));
        assertTrue(messageRecipientRepository.existsByMessageIdAndAccountId(message.getId(), accountA));

        PushRecordDo pushRecord = pushRecordRepository.getByIdempotentKey(
                "MC:" + message.getId() + ":" + accountA, "MESSAGE_CENTER_NOTIFY", accountA).orElseThrow();
        assertEquals(PushState.SENT, pushRecord.getPushState());
        assertEquals("categoryCode,messageId", pushRecord.getExtrasKeys());
        assertNotNull(messageRecipientRepository.findInboxItemByMessageId(accountA, message.getId(),
                Instant.now()).orElseThrow().getId());

        MessageSendResult again = messageSendAppService.send(cmd(categoryCode, bizKey,
                List.of(accountA, accountB), Map.of("operationName", "远程锁车", "state", "SUCCEEDED",
                        "occurredAt", "2026-12-02T08:00:00Z"), true));
        assertEquals(0, again.getAcceptedCount());
        assertEquals(2, again.getSkippedCount());
        assertEquals(1, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM tb_message WHERE biz_key = ?", Integer.class, bizKey));
    }

    @Test
    @DisplayName("TC-004-02：模板非 MC / 缺变量 / 未声明键 / deepLink 非法 → 400 且零落库零通道调用")
    void invalidRequestsPersistNothing() {
        String categoryCode = createCategory();
        String accountId = "acc-" + UUID.randomUUID();

        MessageSendCmd wrongType = cmd(categoryCode, null, List.of(accountId),
                Map.of("operationName", "x", "state", "SUCCEEDED", "occurredAt", "2026-12-02T08:00:00Z"), false);
        wrongType.setTemplateCode("REMOTE_OPERATION_SUCCEEDED");
        assertThrows(BusinessException.class, () -> messageSendAppService.send(wrongType));

        MessageSendCmd missingParam = cmd(categoryCode, null, List.of(accountId),
                Map.of("operationName", "x", "state", "SUCCEEDED"), false);
        assertThrows(BusinessException.class, () -> messageSendAppService.send(missingParam));

        MessageSendCmd undeclared = cmd(categoryCode, null, List.of(accountId),
                Map.of("operationName", "x", "state", "SUCCEEDED", "occurredAt", "2026-12-02T08:00:00Z",
                        "unknownKey", "v"), false);
        assertThrows(BusinessException.class, () -> messageSendAppService.send(undeclared));

        MessageSendCmd badDeepLink = cmd(categoryCode, null, List.of(accountId),
                Map.of("operationName", "x", "state", "SUCCEEDED", "occurredAt", "2026-12-02T08:00:00Z"), false);
        badDeepLink.setDeepLink("http://app.example.com/message");
        assertThrows(BusinessException.class, () -> messageSendAppService.send(badDeepLink));

        assertEquals(0, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM tb_message WHERE category_code = ?", Integer.class, categoryCode));
        verify(exDeviceService, never()).getPushTargets(any());
    }

    @Test
    @DisplayName("TC-004-03：推送 5xx 不影响消息受理与落库")
    void pushFailureDoesNotRollbackMessage() {
        String categoryCode = createCategory();
        String accountId = "acc-" + UUID.randomUUID();
        String bizKey = "BIZ-" + UUID.randomUUID();
        when(exDeviceService.getPushTargets(accountId)).thenReturn(List.of(target()));
        when(exMpPushService.push(any(), any(), any()))
                .thenReturn(PushDeliveryResult.retryable("503", "CHANNEL_ERROR"));

        MessageSendResult result = messageSendAppService.send(cmd(categoryCode, bizKey, List.of(accountId),
                Map.of("operationName", "远程锁车", "state", "FAILED",
                        "occurredAt", "2026-12-02T08:00:00Z"), true));
        assertEquals(1, result.getAcceptedCount());

        MessageDo message = messageRepository.getByBizKey(bizKey, MC_TEMPLATE).orElseThrow();
        assertEquals(MessageState.PUBLISHED, message.getMessageState());
        PushRecordDo record = pushRecordRepository.getByIdempotentKey(
                "MC:" + message.getId() + ":" + accountId, "MESSAGE_CENTER_NOTIFY", accountId).orElseThrow();
        assertEquals(PushState.PENDING, record.getPushState());
        assertNotNull(record.getNextRetryTime());
    }

    private MessageSendCmd cmd(String categoryCode, String bizKey, List<String> accounts,
                               Map<String, Object> params, boolean pushEnabled) {
        return MessageSendCmd.builder()
                .categoryCode(categoryCode)
                .templateCode(MC_TEMPLATE)
                .accountIds(accounts)
                .params(params)
                .deepLink("iovapp://message/detail")
                .bizKey(bizKey)
                .pushEnabled(pushEnabled)
                .pushTemplateCode(pushEnabled ? PUSH_TEMPLATE : null)
                .build();
    }

    private String createCategory() {
        String code = "TC" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        Instant now = Instant.now().truncatedTo(ChronoUnit.MILLIS);
        messageCategoryRepository.save(MessageCategoryDo.builder()
                .code(code)
                .name("测试分类")
                .sort(0)
                .rowVersion(1)
                .rowValid(true)
                .createTime(now)
                .createBy("tester")
                .modifyTime(now)
                .modifyBy("tester")
                .build());
        return code;
    }

    private PushTarget target() {
        return PushTarget.builder()
                .deviceId("device-1")
                .clientType("MOBILE")
                .channel("JPUSH")
                .pushToken("token-1")
                .build();
    }

}
