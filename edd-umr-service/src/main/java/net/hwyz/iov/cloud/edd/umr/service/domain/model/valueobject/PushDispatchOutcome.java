package net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 账号级投递结果汇总。
 * <p>
 * 账号级 SENT 仅表示至少一个 JPUSH 设备被通道受理，不代表全部设备成功或端上可见。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PushDispatchOutcome {

    /**
     * 是否存在有效 JPUSH 目标
     */
    private boolean hasValidTarget;
    /**
     * 是否至少一个设备成功
     */
    private boolean delivered;
    /**
     * 是否存在可重试失败
     */
    private boolean retryable;
    /**
     * 尝试设备数
     */
    private int attempted;
    /**
     * 成功设备数
     */
    private int succeeded;
    /**
     * 首个成功的外部消息标识
     */
    private String externalMsgId;
    /**
     * 最后一次外部结果码
     */
    private String externalCode;
    /**
     * 稳定失败原因
     */
    private String failReason;

    /**
     * 无有效 JPUSH 目标。
     *
     * @return 结果
     */
    public static PushDispatchOutcome noTarget() {
        return PushDispatchOutcome.builder()
                .hasValidTarget(false)
                .delivered(false)
                .retryable(false)
                .failReason(PushFailReasons.NO_PUSH_TARGET)
                .build();
    }

    /**
     * CIAM 显式技术异常（可在预算内重试）。
     *
     * @return 结果
     */
    public static PushDispatchOutcome accountUnavailable() {
        return PushDispatchOutcome.builder()
                .hasValidTarget(true)
                .delivered(false)
                .retryable(true)
                .failReason(PushFailReasons.ACCOUNT_UNAVAILABLE)
                .build();
    }

}
