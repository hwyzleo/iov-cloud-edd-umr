package net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject;

import net.hwyz.iov.cloud.edd.umr.service.domain.exception.UmrErrorCode;
import net.hwyz.iov.cloud.framework.common.exception.BusinessException;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;

/**
 * 消息列表游标：base64url(publishTimeEpochMilli:id)。
 * <p>
 * 游标只承载排序位置，不含账号等敏感信息。
 *
 * @author hwyz_leo
 */
public final class MessageCursor {

    private static final String SEPARATOR = ":";

    private final Instant publishTime;
    private final Long id;

    private MessageCursor(Instant publishTime, Long id) {
        this.publishTime = publishTime;
        this.id = id;
    }

    /**
     * 构造游标。
     *
     * @param publishTime 发布时间
     * @param id          消息主键
     * @return 游标；任一为空返回 null
     */
    public static MessageCursor of(Instant publishTime, Long id) {
        if (publishTime == null || id == null) {
            return null;
        }
        return new MessageCursor(publishTime, id);
    }

    /**
     * 解析游标。
     *
     * @param cursor 编码后的游标
     * @return 游标；空值返回 null
     * @throws BusinessException 游标格式非法
     */
    public static MessageCursor decode(String cursor) {
        if (cursor == null || cursor.isBlank()) {
            return null;
        }
        String text;
        try {
            text = new String(Base64.getUrlDecoder().decode(cursor.trim()), StandardCharsets.UTF_8);
        } catch (IllegalArgumentException e) {
            throw invalid();
        }
        int index = text.indexOf(SEPARATOR);
        if (index <= 0 || index == text.length() - 1) {
            throw invalid();
        }
        try {
            Instant publishTime = Instant.ofEpochMilli(Long.parseLong(text.substring(0, index)));
            Long id = Long.valueOf(text.substring(index + 1));
            if (id <= 0) {
                throw invalid();
            }
            return new MessageCursor(publishTime, id);
        } catch (NumberFormatException e) {
            throw invalid();
        }
    }

    /**
     * 编码游标。
     *
     * @return base64url 字符串
     */
    public String encode() {
        String text = publishTime.toEpochMilli() + SEPARATOR + id;
        return Base64.getUrlEncoder().withoutPadding()
                .encodeToString(text.getBytes(StandardCharsets.UTF_8));
    }

    public Instant getPublishTime() {
        return publishTime;
    }

    public Long getId() {
        return id;
    }

    private static BusinessException invalid() {
        return new BusinessException(UmrErrorCode.INVALID_PARAM, "cursor 非法");
    }

}
