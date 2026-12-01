package net.hwyz.iov.cloud.edd.umr.service.adapter.web.util;

import net.hwyz.iov.cloud.framework.common.exception.BusinessException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TimeParamParserTest {

    @Test
    @DisplayName("空值返回 null")
    void empty() {
        assertNull(TimeParamParser.parseStart(null));
        assertNull(TimeParamParser.parseStart(" "));
    }

    @Test
    @DisplayName("ISO/UTC、空格分隔与日期格式")
    void parseFormats() {
        assertEquals(Instant.parse("2026-11-30T08:12:03Z"),
                TimeParamParser.parseStart("2026-11-30T08:12:03Z"));
        assertEquals(Instant.parse("2026-11-30T08:12:03Z"),
                TimeParamParser.parseStart("2026-11-30 08:12:03"));
        assertEquals(Instant.parse("2026-11-30T00:00:00Z"),
                TimeParamParser.parseStart("2026-11-30"));
        assertEquals(Instant.parse("2026-11-30T23:59:59.999Z"),
                TimeParamParser.parseEnd("2026-11-30"));
    }

    @Test
    @DisplayName("非法时间参数拒绝")
    void invalid() {
        assertThrows(BusinessException.class, () -> TimeParamParser.parseStart("not-a-time"));
    }

}
