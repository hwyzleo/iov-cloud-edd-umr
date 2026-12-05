package net.hwyz.iov.cloud.edd.umr.service.adapter.web.controller.service;

import net.hwyz.iov.cloud.edd.umr.service.BaseTest;
import net.hwyz.iov.cloud.edd.umr.service.domain.gateway.ExDeviceService;
import net.hwyz.iov.cloud.edd.umr.service.domain.gateway.ExMpPushService;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.PushDeliveryResult;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.PushTarget;
import net.hwyz.iov.cloud.framework.web.handler.GlobalExceptionHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 消息中心内部契约入口集成测试（MockMvc + CIAM/极光 Mock）。
 *
 * @author hwyz_leo
 */
class MessageSendControllerIT extends BaseTest {

    @Autowired
    private MessageSendController messageSendController;

    @MockBean
    private ExDeviceService exDeviceService;
    @MockBean
    private ExMpPushService exMpPushService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUpMockMvc() {
        mockMvc = MockMvcBuilders.standaloneSetup(messageSendController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    @DisplayName("合法请求：受理并返回 acceptedCount")
    void acceptValid() throws Exception {
        String accountId = "acc-" + UUID.randomUUID();
        when(exDeviceService.getPushTargets(accountId)).thenReturn(List.of(target()));
        when(exMpPushService.push(any(), any(), any())).thenReturn(PushDeliveryResult.success("200", "msg-it"));

        mockMvc.perform(post("/api/service/message/v1/send")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("VEHICLE", "MC_REMOTE_OPERATION_RESULT", accountId, true)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.acceptedCount").value(1))
                .andExpect(jsonPath("$.skippedCount").value(0));
    }

    @Test
    @DisplayName("模板非 MC：400 参数错误")
    void rejectMpTemplate() throws Exception {
        mockMvc.perform(post("/api/service/message/v1/send")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("VEHICLE", "REMOTE_OPERATION_SUCCEEDED",
                                "acc-" + UUID.randomUUID(), false)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("deepLink 非白名单：400")
    void rejectDeepLink() throws Exception {
        String accountId = "acc-" + UUID.randomUUID();
        String body = "{\"categoryCode\":\"VEHICLE\",\"templateCode\":\"MC_REMOTE_OPERATION_RESULT\","
                + "\"accountIds\":[\"" + accountId + "\"],"
                + "\"params\":{\"operationName\":\"远程锁车\",\"state\":\"SUCCEEDED\","
                + "\"occurredAt\":\"2026-12-02T08:00:00Z\"},"
                + "\"deepLink\":\"http://app.example.com/message\"}";
        mockMvc.perform(post("/api/service/message/v1/send")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("accountIds 为空：400")
    void rejectEmptyAccounts() throws Exception {
        String body = "{\"categoryCode\":\"VEHICLE\",\"templateCode\":\"MC_REMOTE_OPERATION_RESULT\","
                + "\"accountIds\":[],"
                + "\"params\":{\"operationName\":\"x\",\"state\":\"SUCCEEDED\","
                + "\"occurredAt\":\"2026-12-02T08:00:00Z\"}}";
        mockMvc.perform(post("/api/service/message/v1/send")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());
    }

    private String body(String categoryCode, String templateCode, String accountId, boolean pushEnabled) {
        return "{\"categoryCode\":\"" + categoryCode + "\",\"templateCode\":\"" + templateCode + "\","
                + "\"accountIds\":[\"" + accountId + "\"],"
                + "\"params\":{\"operationName\":\"远程锁车\",\"state\":\"SUCCEEDED\","
                + "\"occurredAt\":\"2026-12-02T08:00:00Z\"},"
                + "\"deepLink\":\"iovapp://message/detail\","
                + "\"push\":{\"enabled\":" + pushEnabled + ",\"templateCode\":\"MESSAGE_CENTER_NOTIFY\"}}";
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
