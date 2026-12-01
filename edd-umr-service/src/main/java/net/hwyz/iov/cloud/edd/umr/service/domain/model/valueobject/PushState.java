package net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 投递记录状态。
 * <p>
 * 单向状态机：PENDING → SENT | FAILED；PENDING → PENDING 仅用于重试；终态不得再迁移。
 *
 * @author hwyz_leo
 */
@Getter
@AllArgsConstructor
public enum PushState {

    /** 待投递/待重试 **/
    PENDING,
    /** 已受理（至少一个设备成功） **/
    SENT,
    /** 终态失败 **/
    FAILED;

    /**
     * 解析状态名，未知值返回 null。
     *
     * @param value 状态名
     * @return 状态；未知返回 null
     */
    public static PushState of(String value) {
        if (value == null) {
            return null;
        }
        for (PushState state : values()) {
            if (state.name().equals(value)) {
                return state;
            }
        }
        return null;
    }

}
