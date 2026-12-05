package net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 消息状态机：DRAFT → PUBLISHED → REVOKED。
 *
 * @author hwyz_leo
 */
@Getter
@AllArgsConstructor
public enum MessageState {

    /**
     * 草稿（APP 不可见）
     */
    DRAFT,
    /**
     * 已发布（APP 可见，受有效期约束）
     */
    PUBLISHED,
    /**
     * 已撤回（APP 不可见）
     */
    REVOKED;

    /**
     * 解析状态；非法值返回 null。
     *
     * @param value 状态字符串
     * @return 状态；非法返回 null
     */
    public static MessageState of(String value) {
        if (value == null) {
            return null;
        }
        for (MessageState state : values()) {
            if (state.name().equals(value)) {
                return state;
            }
        }
        return null;
    }

}
