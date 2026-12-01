package net.hwyz.iov.cloud.edd.umr.service.adapter.web.util;

import net.hwyz.iov.cloud.edd.umr.service.domain.exception.UmrErrorCode;
import net.hwyz.iov.cloud.framework.common.exception.BusinessException;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

/**
 * MPT 查询时间参数解析（显式 UTC）。
 *
 * @author hwyz_leo
 */
public final class TimeParamParser {

    private static final DateTimeFormatter DATE_TIME =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter DATE_TIME_T =
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");

    private TimeParamParser() {
    }

    /**
     * 解析开始时间（含）。
     *
     * @param value 原始值
     * @return Instant；空值返回 null
     */
    public static Instant parseStart(String value) {
        return parse(value, false);
    }

    /**
     * 解析结束时间（含）。
     *
     * @param value 原始值
     * @return Instant；空值返回 null
     */
    public static Instant parseEnd(String value) {
        return parse(value, true);
    }

    private static Instant parse(String value, boolean endOfDay) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String text = value.trim();
        try {
            return Instant.parse(text);
        } catch (DateTimeParseException ignored) {
            // try other formats
        }
        try {
            return OffsetDateTime.parse(text).toInstant();
        } catch (DateTimeParseException ignored) {
            // try other formats
        }
        try {
            LocalDateTime dateTime = text.contains("T")
                    ? LocalDateTime.parse(text, DATE_TIME_T)
                    : LocalDateTime.parse(text, DATE_TIME);
            return dateTime.toInstant(ZoneOffset.UTC);
        } catch (DateTimeParseException ignored) {
            // try date
        }
        try {
            LocalDate date = LocalDate.parse(text);
            return endOfDay
                    ? date.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant().minusMillis(1)
                    : date.atStartOfDay(ZoneOffset.UTC).toInstant();
        } catch (DateTimeParseException e) {
            throw new BusinessException(UmrErrorCode.INVALID_PARAM, "时间参数格式非法: " + text);
        }
    }

}
