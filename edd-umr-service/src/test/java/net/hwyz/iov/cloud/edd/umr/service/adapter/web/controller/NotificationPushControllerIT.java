package net.hwyz.iov.cloud.edd.umr.service.adapter.web.controller;

import net.hwyz.iov.cloud.edd.umr.service.BaseTest;
import net.hwyz.iov.cloud.edd.umr.service.domain.gateway.ExDeviceService;
import net.hwyz.iov.cloud.edd.umr.service.domain.gateway.ExMpPushService;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.PushRecordDo;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.PushDeliveryResult;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.PushState;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.PushTarget;
import net.hwyz.iov.cloud.edd.umr.service.domain.repository.PushRecordRepository;
import net.hwyz.iov.cloud.edd.umr.service.infrastructure.persistence.mapper.PushRecordMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import net.hwyz.iov.cloud.edd.umr.service.adapter.web.controller.service.NotificationPushController;
import net.hwyz.iov.cloud.edd.umr.service.adapter.web.controller.service.PushServiceController;
import net.hwyz.iov.cloud.framework.web.handler.GlobalExceptionHandler;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 冻结契约入口与旧入口回归集成测试（CIAM/极光 Mock）。
 *
 * @author hwyz_leo
 */
class NotificationPushControllerIT extends BaseTest {

    @Autowired
    private NotificationPushController notificationPushController;
    @Autowired
    private PushServiceController pushServiceController;
    @Autowired
    private PushRecordRepository pushRecordRepository;
    @Autowired
    private PushRecordMapper pushRecordMapper;

    @MockBean
    private ExDeviceService exDeviceService;
    @MockBean
    private ExMpPushService exMpPushService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUpMockMvc() {
        mockMvc = MockMvcBuilders.standaloneSetup(notificationPushController, pushServiceController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    @DisplayName("新入口：合法请求受理并落 SENT；重复请求幂等不重复投递")
    void newEntryAndIdempotency() throws Exception {
        String operationId = "IT-" + UUID.randomUUID();
        when(exDeviceService.getPushTargets("1000001")).thenReturn(List.of(target()));
        when(exMpPushService.push(any(), any(), any()))
                .thenReturn(PushDeliveryResult.success("200", "msg-it"));

        String body = "{\"operationId\":\"" + operationId + "\",\"accountId\":\"1000001\","
                + "\"vin\":\"LSVAM4185E2170001\",\"state\":\"SUCCEEDED\","
                + "\"occurredAt\":\"2026-11-30T08:12:03.120Z\"}";

        mockMvc.perform(post("/api/service/notification/v1/push")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk());

        PushRecordDo record = pushRecordRepository
                .getByIdempotentKey(operationId, "REMOTE_OPERATION_SUCCEEDED", "1000001")
                .orElseThrow();
        assertEquals(PushState.SENT, record.getPushState());
        assertEquals("LSV*********0001", record.getVinMasked());
        assertEquals(64, record.getVinHash().length());

        mockMvc.perform(post("/api/service/notification/v1/push")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk());

        verify(exMpPushService, times(1)).push(any(), any(), any());
    }

    @Test
    @DisplayName("新入口：occurredAt 非 UTC Z → 400 参数错误且不落记录")
    void invalidOccurredAt() throws Exception {
        long before = pushRecordMapper.selectCount(null);
        String body = "{\"operationId\":\"IT-" + UUID.randomUUID() + "\",\"accountId\":\"1000001\","
                + "\"state\":\"SUCCEEDED\",\"occurredAt\":\"2026-11-30T08:12:03+08:00\"}";
        mockMvc.perform(post("/api/service/notification/v1/push")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());
        assertEquals(before, pushRecordMapper.selectCount(null));
    }

    @Test
    @DisplayName("新入口：契约外未知字段 fail-closed 400 且不落记录")
    void unknownFieldRejected() throws Exception {
        long before = pushRecordMapper.selectCount(null);
        String body = "{\"operationId\":\"IT-" + UUID.randomUUID() + "\",\"accountId\":\"1000001\","
                + "\"state\":\"SUCCEEDED\",\"occurredAt\":\"2026-11-30T08:12:03Z\",\"unexpected\":1}";
        mockMvc.perform(post("/api/service/notification/v1/push")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());
        assertEquals(before, pushRecordMapper.selectCount(null));
    }

    @Test
    @DisplayName("旧入口：无 bizKey/eventType 保持基线行为且零记录")
    void legacyBaselineZeroRecord() throws Exception {
        long before = pushRecordMapper.selectCount(null);
        when(exDeviceService.getPushTargets("1000001")).thenReturn(List.of(target()));
        when(exMpPushService.push(any(), any(), any()))
                .thenReturn(PushDeliveryResult.success("200", "msg-legacy"));

        mockMvc.perform(post("/service/push/singleMobile")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"accountId\":\"1000001\",\"msgTemplateCode\":\"MP_000001\","
                                + "\"extras\":{\"cmdId\":\"1\"}}"))
                .andExpect(status().isOk());

        assertEquals(before, pushRecordMapper.selectCount(null));
        verify(exMpPushService, times(1)).push(eq("token-1"), any(), any());
    }

    @Test
    @DisplayName("旧入口：bizKey+eventType 启用记录")
    void legacyRecordMode() throws Exception {
        String bizKey = "BIZ-" + UUID.randomUUID();
        when(exDeviceService.getPushTargets("1000001")).thenReturn(List.of(target()));
        when(exMpPushService.push(any(), any(), any()))
                .thenReturn(PushDeliveryResult.success("200", "msg-legacy"));

        mockMvc.perform(post("/service/push/singleMobile")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"accountId\":\"1000001\",\"msgTemplateCode\":\"MP_000001\","
                                + "\"extras\":{\"cmdId\":\"1\"},\"bizKey\":\"" + bizKey + "\","
                                + "\"eventType\":\"REMOTE_OPERATION_SUCCEEDED\"}"))
                .andExpect(status().isOk());

        PushRecordDo record = pushRecordRepository
                .getByIdempotentKey(bizKey, "REMOTE_OPERATION_SUCCEEDED", "1000001")
                .orElseThrow();
        assertEquals(PushState.SENT, record.getPushState());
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
