package net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 消息来源。
 *
 * @author hwyz_leo
 */
@Getter
@AllArgsConstructor
public enum MessageSource {

    /**
     * 业务服务内部契约
     */
    API,
    /**
     * 管理后台人工发布
     */
    MPT;

    /**
     * 解析来源；非法值返回 null。
     *
     * @param value 来源字符串
     * @return 来源；非法返回 null
     */
    public static MessageSource of(String value) {
        if (value == null) {
            return null;
        }
        for (MessageSource source : values()) {
            if (source.name().equals(value)) {
                return source;
            }
        }
        return null;
    }

}
