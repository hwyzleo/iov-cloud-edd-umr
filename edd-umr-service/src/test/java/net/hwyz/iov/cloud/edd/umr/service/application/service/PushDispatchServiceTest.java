package net.hwyz.iov.cloud.edd.umr.service.application.service;

import net.hwyz.iov.cloud.edd.umr.service.domain.gateway.ExDeviceService;
import net.hwyz.iov.cloud.edd.umr.service.domain.gateway.ExMpPushService;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.service.AllValidMobilePushTargetSelectionPolicy;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.MessageVo;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.NotificationVo;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.PushDeliveryResult;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.PushDispatchOutcome;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.PushFailReasons;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.PushTarget;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PushDispatchServiceTest {

    @Mock
    private ExDeviceService exDeviceService;
    @Mock
    private ExMpPushService exMpPushService;

    private PushDispatchService service;
    private final NotificationVo notification = NotificationVo.builder().alert("标题").build();
    private final MessageVo message = MessageVo.builder().title("标题").msgContent("内容").build();

    @BeforeEach
    void setUp() {
        service = new PushDispatchService(exDeviceService, exMpPushService,
                new AllValidMobilePushTargetSelectionPolicy());
    }

    @Test
    @DisplayName("CIAM 返回 null/空：NO_PUSH_TARGET 且不调用极光")
    void noTargets() {
        when(exDeviceService.getPushTargets("a")).thenReturn(null);
        PushDispatchOutcome outcome = service.dispatch("a", notification, message);
        assertFalse(outcome.isHasValidTarget());
        assertEquals(PushFailReasons.NO_PUSH_TARGET, outcome.getFailReason());
        verify(exMpPushService, never()).push(any(), any(), any());
    }

    @Test
    @DisplayName("仅非 JPUSH 通道：跳过且不调用极光")
    void unsupportedChannel() {
        when(exDeviceService.getPushTargets("a")).thenReturn(List.of(target("d1", "APNS", "t1")));
        PushDispatchOutcome outcome = service.dispatch("a", notification, message);
        assertFalse(outcome.isHasValidTarget());
        assertEquals(PushFailReasons.NO_PUSH_TARGET, outcome.getFailReason());
        verify(exMpPushService, never()).push(any(), any(), any());
    }

    @Test
    @DisplayName("多设备首次全量遍历：至少一台成功即账号级 SENT")
    void atLeastOneSuccess() {
        when(exDeviceService.getPushTargets("a")).thenReturn(List.of(
                target("d1", "JPUSH", "t1"),
                target("d2", "JPUSH", "t2"),
                target("d3", "JPUSH", "t3")));
        when(exMpPushService.push(eq("t1"), any(), any()))
                .thenReturn(PushDeliveryResult.nonRetryable("1003", PushFailReasons.CHANNEL_REJECTED));
        when(exMpPushService.push(eq("t2"), any(), any()))
                .thenReturn(PushDeliveryResult.success("200", "msg-2"));
        when(exMpPushService.push(eq("t3"), any(), any()))
                .thenReturn(PushDeliveryResult.retryable("500", PushFailReasons.CHANNEL_ERROR));

        PushDispatchOutcome outcome = service.dispatch("a", notification, message);

        assertTrue(outcome.isDelivered());
        assertEquals(3, outcome.getAttempted());
        assertEquals(1, outcome.getSucceeded());
        assertEquals("msg-2", outcome.getExternalMsgId());
        verify(exMpPushService).push(eq("t1"), any(), any());
        verify(exMpPushService).push(eq("t2"), any(), any());
        verify(exMpPushService).push(eq("t3"), any(), any());
    }

    @Test
    @DisplayName("零成功且存在可重试失败：可重试")
    void zeroSuccessRetryable() {
        when(exDeviceService.getPushTargets("a")).thenReturn(List.of(target("d1", "JPUSH", "t1")));
        when(exMpPushService.push(eq("t1"), any(), any()))
                .thenReturn(PushDeliveryResult.retryable("503", PushFailReasons.CHANNEL_ERROR));

        PushDispatchOutcome outcome = service.dispatch("a", notification, message);
        assertFalse(outcome.isDelivered());
        assertTrue(outcome.isRetryable());
        assertEquals("503", outcome.getExternalCode());
    }

    @Test
    @DisplayName("零成功且全部不可重试：不可重试")
    void zeroSuccessNonRetryable() {
        when(exDeviceService.getPushTargets("a")).thenReturn(List.of(target("d1", "JPUSH", "t1")));
        when(exMpPushService.push(eq("t1"), any(), any()))
                .thenReturn(PushDeliveryResult.nonRetryable("400", PushFailReasons.CHANNEL_REJECTED));

        PushDispatchOutcome outcome = service.dispatch("a", notification, message);
        assertFalse(outcome.isDelivered());
        assertFalse(outcome.isRetryable());
        assertEquals(PushFailReasons.CHANNEL_REJECTED, outcome.getFailReason());
    }

    @Test
    @DisplayName("仅明确 token 失效时回写 CIAM，使用原 deviceId+token")
    void invalidateOnlyExplicitToken() {
        when(exDeviceService.getPushTargets("a")).thenReturn(List.of(target("d1", "JPUSH", "t1")));
        when(exMpPushService.push(eq("t1"), any(), any()))
                .thenReturn(PushDeliveryResult.invalidToken("1011"));

        service.dispatch("a", notification, message);

        verify(exDeviceService).invalidatePushTarget("d1", "t1", "PUSH_TOKEN_INVALID");
    }

    @Test
    @DisplayName("鉴权/限流/5xx 失败不得清除 token")
    void doNotInvalidateOtherFailures() {
        when(exDeviceService.getPushTargets("a")).thenReturn(List.of(target("d1", "JPUSH", "t1")));
        when(exMpPushService.push(eq("t1"), any(), any()))
                .thenReturn(PushDeliveryResult.nonRetryable("401", PushFailReasons.CHANNEL_REJECTED));
        service.dispatch("a", notification, message);
        verify(exDeviceService, never()).invalidatePushTarget(any(), any(), any());
    }

    @Test
    @DisplayName("单设备异常隔离：其他设备仍继续投递")
    void singleDeviceExceptionIsolated() {
        when(exDeviceService.getPushTargets("a")).thenReturn(List.of(
                target("d1", "JPUSH", "t1"),
                target("d2", "JPUSH", "t2")));
        when(exMpPushService.push(eq("t1"), any(), any())).thenThrow(new RuntimeException("boom"));
        when(exMpPushService.push(eq("t2"), any(), any()))
                .thenReturn(PushDeliveryResult.success("200", "msg-2"));

        PushDispatchOutcome outcome = service.dispatch("a", notification, message);
        assertTrue(outcome.isDelivered());
        assertEquals(2, outcome.getAttempted());
        assertEquals(1, outcome.getSucceeded());
    }

    @Test
    @DisplayName("CIAM 显式异常：ACCOUNT_UNAVAILABLE 可重试")
    void ciamException() {
        when(exDeviceService.getPushTargets("a")).thenThrow(new IllegalStateException("ciam down"));
        PushDispatchOutcome outcome = service.dispatch("a", notification, message);
        assertFalse(outcome.isDelivered());
        assertTrue(outcome.isRetryable());
        assertEquals(PushFailReasons.ACCOUNT_UNAVAILABLE, outcome.getFailReason());
    }

    private PushTarget target(String deviceId, String channel, String token) {
        return PushTarget.builder()
                .deviceId(deviceId)
                .clientType("MOBILE")
                .channel(channel)
                .pushToken(token)
                .build();
    }

}
