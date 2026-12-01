package net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject;

import net.hwyz.iov.cloud.framework.common.exception.BusinessException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PushOccurredAtTest {

    @Test
    @DisplayName("合法 UTC Z 时间：秒级与毫秒级均保留输入精度")
    void parseValid() {
        PushOccurredAt seconds = PushOccurredAt.parse("2026-11-30T08:12:03Z");
        assertEquals(Instant.parse("2026-11-30T08:12:03Z"), seconds.getInstant());
        assertEquals("2026-11-30T08:12:03Z", seconds.format());

        PushOccurredAt millis = PushOccurredAt.parse("2026-11-30T08:12:03.120Z");
        assertEquals("2026-11-30T08:12:03.120Z", millis.format());
    }

    @Test
    @DisplayName("缺失 occurredAt：参数错误")
    void parseMissing() {
        assertThrows(BusinessException.class, () -> PushOccurredAt.parse(null));
        assertThrows(BusinessException.class, () -> PushOccurredAt.parse("  "));
    }

    @Test
    @DisplayName("非法时间形态：偏移、本地时间、纯数字、纳秒、非法日期均拒绝")
    void parseInvalid() {
        assertThrows(BusinessException.class, () -> PushOccurredAt.parse("2026-11-30T08:12:03+08:00"));
        assertThrows(BusinessException.class, () -> PushOccurredAt.parse("2026-11-30 08:12:03"));
        assertThrows(BusinessException.class, () -> PushOccurredAt.parse("1764504000"));
        assertThrows(BusinessException.class, () -> PushOccurredAt.parse("2026-11-30T08:12:03.1234Z"));
        assertThrows(BusinessException.class, () -> PushOccurredAt.parse("2026-02-30T08:12:03Z"));
    }

    @Test
    @DisplayName("由 Instant 重建：有毫秒输出 3 位，无毫秒输出秒级")
    void fromInstant() {
        assertEquals("2026-11-30T08:12:03.120Z",
                PushOccurredAt.fromInstant(Instant.parse("2026-11-30T08:12:03.120Z")).format());
        assertEquals("2026-11-30T08:12:03Z",
                PushOccurredAt.fromInstant(Instant.parse("2026-11-30T08:12:03Z")).format());
    }

}
