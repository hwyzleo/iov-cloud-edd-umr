package net.hwyz.iov.cloud.edd.umr.service.application.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import net.hwyz.iov.cloud.edd.umr.service.application.dto.cmd.LegacyPushCmd;
import net.hwyz.iov.cloud.edd.umr.service.application.dto.cmd.NotificationPushCmd;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.MpMsgTemplateDo;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.PushRecordDo;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.service.ControlledExtrasFactory;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.service.MsgConfigValidator;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.service.VinDeriver;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.MessageVo;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.NotificationVo;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.PushDispatchOutcome;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.PushFailReasons;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.PushState;
import net.hwyz.iov.cloud.edd.umr.service.domain.repository.MpMsgTemplateRepository;
import net.hwyz.iov.cloud.edd.umr.service.domain.repository.PushRecordRepository;
import net.hwyz.iov.cloud.edd.umr.service.infrastructure.config.PushRecordProperties;
import net.hwyz.iov.cloud.framework.common.exception.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PushAppServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-01T00:00:00Z");
    private static final String TEMPLATE_CODE = "REMOTE_OPERATION_SUCCEEDED";

    @Mock
    private MpMsgTemplateRepository templateRepository;
    @Mock
    private PushRecordRepository pushRecordRepository;
    @Mock
    private PushDispatchService pushDispatchService;

    private PushAppService service;
    private PushRecordProperties properties;
    private MpMsgTemplateDo template;

    @BeforeEach
    void setUp() {
        properties = new PushRecordProperties();
        properties.getRetry().setMaxAttempts(3);
        properties.getRetry().setBackoff(java.util.List.of(
                Duration.ofSeconds(30), Duration.ofMinutes(2), Duration.ofMinutes(10)));
        ObjectMapper objectMapper = new ObjectMapper();
        service = new PushAppService(templateRepository, pushRecordRepository, pushDispatchService,
                new ControlledExtrasFactory(objectMapper, true),
                new VinDeriver(true, "unit-test-key"),
                new MsgConfigValidator(objectMapper),
                properties,
                Clock.fixed(NOW, ZoneOffset.UTC));
        template = MpMsgTemplateDo.builder()
                .id(9L)
                .name("远控结果-成功")
                .code(TEMPLATE_CODE)
                .type("MP")
                .msgTitle("远程操作已完成")
                .msgContent("您的车辆远程操作已执行成功。")
                .msgConfig("{\"isNotification\":true,\"isMessage\":true,\"extras\":{\"cmdId\":\"指令ID\"}}")
                .notification(NotificationVo.builder().alert("远程操作已完成").build())
                .message(MessageVo.builder().title("远程操作已完成").msgContent("您的车辆远程操作已执行成功。")
                        .extras(Map.of("cmdId", "指令ID")).build())
                .rowVersion(1)
                .rowValid(true)
                .build();
    }

    @Test
    @DisplayName("缺字段/格式非法/非终态/未知字段：参数错误且不落记录")
    void validationFailClosed() {
        assertThrows(BusinessException.class, () -> service.pushNotification(cmd(null, "SUCCEEDED")));
        assertThrows(BusinessException.class,
                () -> service.pushNotification(cmd("2026-11-30T08:12:03+08:00", "SUCCEEDED")));
        assertThrows(BusinessException.class,
                () -> service.pushNotification(cmd("2026-11-30T08:12:03Z", "PENDING")));

        NotificationPushCmd unknown = cmd("2026-11-30T08:12:03Z", "SUCCEEDED");
        unknown.setUnknownFields(Map.of("foo", "bar"));
        assertThrows(BusinessException.class, () -> service.pushNotification(unknown));
        verify(pushRecordRepository, never()).insertIfAbsent(any());
    }

    @Test
    @DisplayName("契约外模板字段仅忽略告警，不改变推导模板")
    void residualTemplateCodeIgnored() {
        when(templateRepository.getByCode(TEMPLATE_CODE)).thenReturn(Optional.of(template));
        when(pushRecordRepository.insertIfAbsent(any())).thenAnswer(invocation -> {
            PushRecordDo record = invocation.getArgument(0);
            record.setId(1L);
            return true;
        });
        when(pushDispatchService.dispatch(any(), any(), any()))
                .thenReturn(PushDispatchOutcome.builder().hasValidTarget(true).delivered(true)
                        .attempted(1).succeeded(1).externalCode("200").externalMsgId("msg-1").build());

        NotificationPushCmd cmd = cmd("2026-11-30T08:12:03.120Z", "SUCCEEDED");
        cmd.setResidualTemplateCode("SOME_OTHER_TEMPLATE");
        service.pushNotification(cmd);

        ArgumentCaptor<PushRecordDo> captor = ArgumentCaptor.forClass(PushRecordDo.class);
        verify(pushRecordRepository).insertIfAbsent(captor.capture());
        assertEquals(TEMPLATE_CODE, captor.getValue().getTemplateCode());
        verify(pushRecordRepository).markSent(eq(1L), eq(1), eq("200"), eq("msg-1"), any(), any());
    }

    @Test
    @DisplayName("幂等命中：不重复投递")
    void idempotentHit() {
        when(templateRepository.getByCode(TEMPLATE_CODE)).thenReturn(Optional.of(template));
        when(pushRecordRepository.insertIfAbsent(any())).thenReturn(false);

        service.pushNotification(cmd("2026-11-30T08:12:03Z", "SUCCEEDED"));

        verify(pushDispatchService, never()).dispatch(any(), any(), any());
        verify(pushRecordRepository, never()).markSent(any(), anyInt(), any(), any(), any(), any());
    }

    @Test
    @DisplayName("至少一台成功：记录 SENT")
    void successMarksSent() {
        when(templateRepository.getByCode(TEMPLATE_CODE)).thenReturn(Optional.of(template));
        when(pushRecordRepository.insertIfAbsent(any())).thenAnswer(invocation -> {
            PushRecordDo record = invocation.getArgument(0);
            record.setId(1L);
            return true;
        });
        when(pushDispatchService.dispatch(any(), any(), any()))
                .thenReturn(PushDispatchOutcome.builder().hasValidTarget(true).delivered(true)
                        .attempted(2).succeeded(1).externalCode("200").externalMsgId("msg-1").build());

        service.pushNotification(cmd("2026-11-30T08:12:03Z", "SUCCEEDED"));
        verify(pushRecordRepository).markSent(eq(1L), eq(1), eq("200"), eq("msg-1"), any(), any());
    }

    @Test
    @DisplayName("无有效 JPUSH 目标：FAILED/NO_PUSH_TARGET 不重试")
    void noTargetMarksFailed() {
        when(templateRepository.getByCode(TEMPLATE_CODE)).thenReturn(Optional.of(template));
        when(pushRecordRepository.insertIfAbsent(any())).thenAnswer(invocation -> {
            PushRecordDo record = invocation.getArgument(0);
            record.setId(1L);
            return true;
        });
        when(pushDispatchService.dispatch(any(), any(), any())).thenReturn(PushDispatchOutcome.noTarget());

        service.pushNotification(cmd("2026-11-30T08:12:03Z", "SUCCEEDED"));
        verify(pushRecordRepository).markFailed(eq(1L), eq(1), isNull(), eq(PushFailReasons.NO_PUSH_TARGET), any());
    }

    @Test
    @DisplayName("零成功可重试：按 backoff[0] 安排重试")
    void retryableSchedulesRetry() {
        when(templateRepository.getByCode(TEMPLATE_CODE)).thenReturn(Optional.of(template));
        when(pushRecordRepository.insertIfAbsent(any())).thenAnswer(invocation -> {
            PushRecordDo record = invocation.getArgument(0);
            record.setId(1L);
            return true;
        });
        when(pushDispatchService.dispatch(any(), any(), any()))
                .thenReturn(PushDispatchOutcome.builder().hasValidTarget(true).delivered(false)
                        .retryable(true).externalCode("503").failReason(PushFailReasons.CHANNEL_ERROR).build());

        service.pushNotification(cmd("2026-11-30T08:12:03Z", "SUCCEEDED"));
        verify(pushRecordRepository).scheduleRetry(eq(1L), eq(1), eq(0),
                eq(NOW.plusSeconds(30)), eq("503"), eq(PushFailReasons.CHANNEL_ERROR));
    }

    @Test
    @DisplayName("重试耗尽：FAILED/RETRY_EXHAUSTED")
    void retryExhausted() {
        PushRecordDo record = retryRecord(3);
        when(templateRepository.getByCode(TEMPLATE_CODE)).thenReturn(Optional.of(template));
        when(pushDispatchService.dispatch(any(), any(), any()))
                .thenReturn(PushDispatchOutcome.builder().hasValidTarget(true).delivered(false)
                        .retryable(true).externalCode("503").failReason(PushFailReasons.CHANNEL_ERROR).build());

        service.retry(record);
        verify(pushRecordRepository).markFailed(eq(1L), eq(2), eq("503"),
                eq(PushFailReasons.RETRY_EXHAUSTED), any());
    }

    @Test
    @DisplayName("VIN 仅落掩码与 HMAC，不落明文")
    void vinMinimized() {
        when(templateRepository.getByCode(TEMPLATE_CODE)).thenReturn(Optional.of(template));
        when(pushRecordRepository.insertIfAbsent(any())).thenAnswer(invocation -> {
            PushRecordDo record = invocation.getArgument(0);
            record.setId(1L);
            return true;
        });
        when(pushDispatchService.dispatch(any(), any(), any())).thenReturn(PushDispatchOutcome.noTarget());
        NotificationPushCmd cmd = cmd("2026-11-30T08:12:03Z", "SUCCEEDED");
        cmd.setVin("LSVAM4185E2170001");

        service.pushNotification(cmd);

        ArgumentCaptor<PushRecordDo> captor = ArgumentCaptor.forClass(PushRecordDo.class);
        verify(pushRecordRepository).insertIfAbsent(captor.capture());
        assertEquals("LSV*********0001", captor.getValue().getVinMasked());
        assertEquals(64, captor.getValue().getVinHash().length());
        assertTrue(!captor.getValue().getVinHash().contains("LSVAM4185E2170001"));
    }

    @Test
    @DisplayName("新入口受控 extras：固定键、摘要与键名落库")
    void controlledExtrasPersisted() {
        when(templateRepository.getByCode(TEMPLATE_CODE)).thenReturn(Optional.of(template));
        when(pushRecordRepository.insertIfAbsent(any())).thenAnswer(invocation -> {
            PushRecordDo record = invocation.getArgument(0);
            record.setId(1L);
            return true;
        });
        when(pushDispatchService.dispatch(any(), any(), any())).thenReturn(PushDispatchOutcome.noTarget());

        service.pushNotification(cmd("2026-11-30T08:12:03.120Z", "SUCCEEDED"));

        ArgumentCaptor<PushRecordDo> captor = ArgumentCaptor.forClass(PushRecordDo.class);
        verify(pushRecordRepository).insertIfAbsent(captor.capture());
        assertEquals("action,capability,occurredAt,operationId,state", captor.getValue().getExtrasKeys());
        assertEquals(64, captor.getValue().getExtrasDigest().length());
        assertEquals(Instant.parse("2026-11-30T08:12:03.120Z"), captor.getValue().getOccurredAt());
    }

    @Test
    @DisplayName("旧入口无 bizKey/eventType：保持基线行为，不落记录")
    void legacyBaselineNoRecord() {
        when(templateRepository.getByCode(TEMPLATE_CODE)).thenReturn(Optional.of(template));
        when(pushDispatchService.dispatch(any(), any(), any())).thenReturn(PushDispatchOutcome.noTarget());

        service.pushSingleMobile(LegacyPushCmd.builder()
                .accountId("1000001")
                .msgTemplateCode(TEMPLATE_CODE)
                .extras(Map.of("cmdId", "1", "unknown", "x"))
                .build());

        verify(pushRecordRepository, never()).insertIfAbsent(any());
        verify(pushDispatchService).dispatch(eq("1000001"), any(), any());
    }

    @Test
    @DisplayName("旧入口键不完整：保持基线行为并告警，不落记录")
    void legacyIncompleteKey() {
        when(templateRepository.getByCode(TEMPLATE_CODE)).thenReturn(Optional.of(template));
        when(pushDispatchService.dispatch(any(), any(), any())).thenReturn(PushDispatchOutcome.noTarget());

        service.pushSingleMobile(LegacyPushCmd.builder()
                .accountId("1000001")
                .msgTemplateCode(TEMPLATE_CODE)
                .bizKey("biz-1")
                .build());

        verify(pushRecordRepository, never()).insertIfAbsent(any());
    }

    @Test
    @DisplayName("旧入口 bizKey+eventType：启用记录，幂等键为 bizKey/eventType/accountId")
    void legacyRecordMode() {
        when(templateRepository.getByCode(TEMPLATE_CODE)).thenReturn(Optional.of(template));
        when(pushRecordRepository.insertIfAbsent(any())).thenAnswer(invocation -> {
            PushRecordDo record = invocation.getArgument(0);
            record.setId(1L);
            return true;
        });
        when(pushDispatchService.dispatch(any(), any(), any())).thenReturn(PushDispatchOutcome.noTarget());

        service.pushSingleMobile(LegacyPushCmd.builder()
                .accountId("1000001")
                .msgTemplateCode(TEMPLATE_CODE)
                .extras(Map.of("cmdId", "1", "unknown", "x"))
                .bizKey("biz-1")
                .eventType("REMOTE_OPERATION_SUCCEEDED")
                .build());

        ArgumentCaptor<PushRecordDo> captor = ArgumentCaptor.forClass(PushRecordDo.class);
        verify(pushRecordRepository).insertIfAbsent(captor.capture());
        assertEquals("biz-1", captor.getValue().getOperationId());
        assertEquals("REMOTE_OPERATION_SUCCEEDED", captor.getValue().getEventType());
        assertEquals("1000001", captor.getValue().getTargetAccountId());
        assertEquals("cmdId", captor.getValue().getExtrasKeys());
        assertEquals(PushState.PENDING, captor.getValue().getPushState());
    }

    @Test
    @DisplayName("重试时模板缺失：FAILED/TEMPLATE_NOT_FOUND")
    void retryTemplateMissing() {
        when(templateRepository.getByCode(TEMPLATE_CODE)).thenReturn(Optional.empty());
        service.retry(retryRecord(1));
        verify(pushRecordRepository).markFailed(eq(1L), eq(2), isNull(),
                eq(PushFailReasons.TEMPLATE_NOT_FOUND), any());
    }

    @Test
    @DisplayName("重试成功：SENT")
    void retrySuccess() {
        when(templateRepository.getByCode(TEMPLATE_CODE)).thenReturn(Optional.of(template));
        when(pushDispatchService.dispatch(any(), any(), any()))
                .thenReturn(PushDispatchOutcome.builder().hasValidTarget(true).delivered(true)
                        .attempted(1).succeeded(1).externalCode("200").externalMsgId("msg-2").build());
        service.retry(retryRecord(1));
        verify(pushRecordRepository).markSent(eq(1L), eq(2), eq("200"), eq("msg-2"), any(), any());
    }

    private NotificationPushCmd cmd(String occurredAt, String state) {
        return NotificationPushCmd.builder()
                .operationId("OP-1")
                .accountId("1000001")
                .state(state)
                .occurredAt(occurredAt)
                .build();
    }

    private PushRecordDo retryRecord(int retryCount) {
        return PushRecordDo.builder()
                .id(1L)
                .operationId("OP-1")
                .eventType(TEMPLATE_CODE)
                .targetAccountId("1000001")
                .bizKey("")
                .templateCode(TEMPLATE_CODE)
                .pushState(PushState.PENDING)
                .retryCount(retryCount)
                .occurredAt(Instant.parse("2026-11-30T08:12:03.120Z"))
                .rowVersion(2)
                .rowValid(true)
                .build();
    }

}
