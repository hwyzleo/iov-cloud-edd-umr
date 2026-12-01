package net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 远程操作终态与事件类型/模板代码映射。
 *
 * @author hwyz_leo
 */
@Getter
@AllArgsConstructor
public enum PushEventState {

    /** 成功 **/
    SUCCEEDED("REMOTE_OPERATION_SUCCEEDED"),
    /** 部分完成 **/
    PARTIAL("REMOTE_OPERATION_PARTIAL"),
    /** 失败 **/
    FAILED("REMOTE_OPERATION_FAILED"),
    /** 超时 **/
    TIMED_OUT("REMOTE_OPERATION_TIMED_OUT");

    private final String eventType;

    /**
     * 解析终态；仅接受冻结契约的四个终态。
     *
     * @param value 状态字符串
     * @return 终态；非法或非终态返回 null
     */
    public static PushEventState ofTerminal(String value) {
        if (value == null) {
            return null;
        }
        for (PushEventState state : values()) {
            if (state.name().equals(value)) {
                return state;
            }
        }
        return null;
    }

    /**
     * 模板代码恒等于事件类型。
     *
     * @return 模板代码
     */
    public String templateCode() {
        return eventType;
    }

}
