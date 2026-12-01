package net.hwyz.iov.cloud.edd.umr.service.infrastructure.gateway;

import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.PushDeliveryResult;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.PushFailReasons;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JiguangResultClassifierTest {

    @Test
    @DisplayName("HTTP 200 无 error：成功并取 msg_id")
    void success() {
        PushDeliveryResult result = JiguangResultClassifier.classify(200,
                "{\"sendno\":\"0\",\"msg_id\":\"123456\"}");
        assertTrue(result.isSuccess());
        assertEquals("123456", result.getExternalMsgId());
        assertEquals("200", result.getExternalCode());
    }

    @Test
    @DisplayName("HTTP 200 无消息标识仍记为成功")
    void successWithoutMsgId() {
        assertTrue(JiguangResultClassifier.classify(200, "{\"sendno\":\"0\"}").isSuccess());
        assertTrue(JiguangResultClassifier.classify(200, "").isSuccess());
    }

    @Test
    @DisplayName("HTTP 200 含 error.code：不可重试；1011 标记 token 失效")
    void channelRejected() {
        PushDeliveryResult normal = JiguangResultClassifier.classify(200,
                "{\"error\":{\"code\":1003,\"message\":\"bad\"}}");
        assertFalse(normal.isSuccess());
        assertFalse(normal.isRetryable());
        assertFalse(normal.isInvalidToken());
        assertEquals("1003", normal.getExternalCode());
        assertEquals(PushFailReasons.CHANNEL_REJECTED, normal.getFailReason());

        PushDeliveryResult invalid = JiguangResultClassifier.classify(200,
                "{\"error\":{\"code\":1011,\"message\":\"cannot find user\"}}");
        assertTrue(invalid.isInvalidToken());
        assertFalse(invalid.isRetryable());
        assertEquals("1011", invalid.getExternalCode());
    }

    @Test
    @DisplayName("HTTP 429/5xx 可重试；400/401/403/404 不可重试")
    void httpClassification() {
        assertTrue(JiguangResultClassifier.classify(429, "").isRetryable());
        assertTrue(JiguangResultClassifier.classify(500, "").isRetryable());
        assertTrue(JiguangResultClassifier.classify(503, "").isRetryable());
        assertFalse(JiguangResultClassifier.classify(400, "").isRetryable());
        assertFalse(JiguangResultClassifier.classify(401, "").isRetryable());
        assertFalse(JiguangResultClassifier.classify(403, "").isRetryable());
        assertFalse(JiguangResultClassifier.classify(404, "").isRetryable());
    }

    @Test
    @DisplayName("HTTP 200 非法 JSON：不可重试 CHANNEL_ERROR")
    void invalidJson() {
        PushDeliveryResult result = JiguangResultClassifier.classify(200, "not-json");
        assertFalse(result.isSuccess());
        assertFalse(result.isRetryable());
        assertEquals(PushFailReasons.CHANNEL_ERROR, result.getFailReason());
    }

}
