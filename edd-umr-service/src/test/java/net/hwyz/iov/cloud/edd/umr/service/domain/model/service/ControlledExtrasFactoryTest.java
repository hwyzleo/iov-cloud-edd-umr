package net.hwyz.iov.cloud.edd.umr.service.domain.model.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.PushEventState;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.PushOccurredAt;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ControlledExtrasFactoryTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    @DisplayName("受控 extras 固定 5 键，capability/action 为 UNKNOWN")
    void buildControlled() {
        ControlledExtrasFactory factory = new ControlledExtrasFactory(objectMapper, true);
        Map<String, Object> extras = factory.build("OP-1", PushEventState.SUCCEEDED,
                PushOccurredAt.parse("2026-11-30T08:12:03.120Z"));
        assertEquals(5, extras.size());
        assertEquals("OP-1", extras.get("operationId"));
        assertEquals("UNKNOWN", extras.get("capability"));
        assertEquals("UNKNOWN", extras.get("action"));
        assertEquals("SUCCEEDED", extras.get("state"));
        assertEquals("2026-11-30T08:12:03.120Z", extras.get("occurredAt"));
    }

    @Test
    @DisplayName("关闭时不携带 extras")
    void disabled() {
        ControlledExtrasFactory factory = new ControlledExtrasFactory(objectMapper, false);
        assertNull(factory.build("OP-1", PushEventState.SUCCEEDED,
                PushOccurredAt.parse("2026-11-30T08:12:03Z")));
    }

    @Test
    @DisplayName("摘要与键名：键排序、稳定、不含值")
    void digestAndKeys() {
        ControlledExtrasFactory factory = new ControlledExtrasFactory(objectMapper, true);
        Map<String, Object> extras = factory.build("OP-1", PushEventState.FAILED,
                PushOccurredAt.parse("2026-11-30T08:12:03Z"));
        String digest1 = factory.digest(extras);
        String digest2 = factory.digest(extras);
        assertEquals(64, digest1.length());
        assertEquals(digest1, digest2);
        assertEquals("action,capability,occurredAt,operationId,state", factory.keys(extras));
        assertNotEquals(digest1, factory.digest(Map.of("a", "b")));
    }

}
