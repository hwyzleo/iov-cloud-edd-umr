package net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject;

import lombok.Getter;
import net.hwyz.iov.cloud.edd.umr.service.domain.exception.UmrErrorCode;
import net.hwyz.iov.cloud.framework.common.exception.BusinessException;

import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 业务发生时间值对象（冻结契约）。
 * <p>
 * 唯一接受 ISO-8601 UTC 带 Z：{@code YYYY-MM-DDTHH:mm:ss[.SSS]Z}，最多 3 位小数；
 * 缺失与格式非法均为参数错误，不做当前时间兜底，不落记录、不投递、不建重试。
 *
 * @author hwyz_leo
 */
@Getter
public final class PushOccurredAt {

    private static final Pattern PATTERN =
            Pattern.compile("^(\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2})(\\.\\d{1,3})?Z$");

    /**
     * 原始合法字符串（保留输入精度，用于受控 extras 输出）
     */
    private final String raw;
    /**
     * 解析后的绝对时刻
     */
    private final Instant instant;

    private PushOccurredAt(String raw, Instant instant) {
        this.raw = raw;
        this.instant = instant;
    }

    /**
     * 解析并校验 occurredAt。
     *
     * @param value 原始值
     * @return 时间值对象
     * @throws BusinessException 缺失或格式非法
     */
    public static PushOccurredAt parse(String value) {
        if (value == null || value.isBlank()) {
            throw new BusinessException(UmrErrorCode.INVALID_PARAM, "occurredAt 缺失");
        }
        String trimmed = value.trim();
        Matcher matcher = PATTERN.matcher(trimmed);
        if (!matcher.matches()) {
            throw new BusinessException(UmrErrorCode.INVALID_PARAM,
                    "occurredAt 格式非法，仅接受 YYYY-MM-DDTHH:mm:ss[.SSS]Z");
        }
        try {
            Instant instant = Instant.parse(trimmed);
            return new PushOccurredAt(trimmed, instant);
        } catch (DateTimeParseException e) {
            throw new BusinessException(UmrErrorCode.INVALID_PARAM, "occurredAt 日期非法");
        }
    }

    /**
     * 格式化为契约口径（与输入保持同一精度）。
     *
     * @return ISO-8601 UTC 带 Z 字符串
     */
    public String format() {
        return raw;
    }

    /**
     * 由已解析时刻重建（用于重试场景）。
     * <p>
     * 有毫秒时输出 3 位小数，否则输出秒级精度。
     *
     * @param instant 绝对时刻
     * @return 时间值对象
     */
    public static PushOccurredAt fromInstant(Instant instant) {
        if (instant == null) {
            return null;
        }
        String text;
        if (instant.getNano() == 0) {
            text = java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss'Z'")
                    .withZone(java.time.ZoneOffset.UTC).format(instant);
        } else {
            text = java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'")
                    .withZone(java.time.ZoneOffset.UTC).format(instant);
        }
        return new PushOccurredAt(text, instant);
    }

}
