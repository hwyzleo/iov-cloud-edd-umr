package net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 消息目标类型。
 *
 * @author hwyz_leo
 */
@Getter
@AllArgsConstructor
public enum MessageTargetType {

    /**
     * 全员公告（按账号首次拉取时物化）
     */
    ALL,
    /**
     * 指定账号列表
     */
    LIST;

    /**
     * 解析目标类型；非法值返回 null。
     *
     * @param value 目标类型字符串
     * @return 目标类型；非法返回 null
     */
    public static MessageTargetType of(String value) {
        if (value == null) {
            return null;
        }
        for (MessageTargetType type : values()) {
            if (type.name().equals(value)) {
                return type;
            }
        }
        return null;
    }

}
