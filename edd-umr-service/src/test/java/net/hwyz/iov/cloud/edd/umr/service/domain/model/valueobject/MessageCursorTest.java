package net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject;

import net.hwyz.iov.cloud.framework.common.exception.BusinessException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MessageCursorTest {

    @Test
    @DisplayName("编码/解码往返一致")
    void roundTrip() {
        Instant publishTime = Instant.parse("2026-12-02T08:00:00.123Z");
        MessageCursor cursor = MessageCursor.of(publishTime, 42L);
        assertNotNull(cursor);
        MessageCursor decoded = MessageCursor.decode(cursor.encode());
        assertEquals(publishTime, decoded.getPublishTime());
        assertEquals(42L, decoded.getId());
    }

    @Test
    @DisplayName("空游标返回 null")
    void empty() {
        assertNull(MessageCursor.decode(null));
        assertNull(MessageCursor.decode(" "));
        assertNull(MessageCursor.of(null, 1L));
        assertNull(MessageCursor.of(Instant.now(), null));
    }

    @Test
    @DisplayName("非法游标拒绝")
    void invalid() {
        assertThrows(BusinessException.class, () -> MessageCursor.decode("not-base64!"));
        assertThrows(BusinessException.class, () -> MessageCursor.decode("bm90LWEtY3Vyc29y"));
    }

}
