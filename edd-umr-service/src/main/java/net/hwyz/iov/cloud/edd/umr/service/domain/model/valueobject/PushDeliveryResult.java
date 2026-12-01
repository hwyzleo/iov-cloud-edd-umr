package net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 单设备通道投递结果。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PushDeliveryResult {

    /**
     * 通道是否明确受理
     */
    private boolean success;
    /**
     * 是否可重试
     */
    private boolean retryable;
    /**
     * 是否明确 token 失效/未注册（仅此情况允许回写 CIAM）
     */
    private boolean invalidToken;
    /**
     * 外部通道结果码
     */
    private String externalCode;
    /**
     * 外部通道消息标识
     */
    private String externalMsgId;
    /**
     * 稳定失败原因
     */
    private String failReason;

    public static PushDeliveryResult success(String externalCode, String externalMsgId) {
        return PushDeliveryResult.builder()
                .success(true)
                .externalCode(externalCode)
                .externalMsgId(externalMsgId)
                .build();
    }

    public static PushDeliveryResult nonRetryable(String externalCode, String failReason) {
        return PushDeliveryResult.builder()
                .success(false)
                .retryable(false)
                .externalCode(externalCode)
                .failReason(failReason)
                .build();
    }

    public static PushDeliveryResult invalidToken(String externalCode) {
        return PushDeliveryResult.builder()
                .success(false)
                .retryable(false)
                .invalidToken(true)
                .externalCode(externalCode)
                .failReason(PushFailReasons.CHANNEL_REJECTED)
                .build();
    }

    public static PushDeliveryResult retryable(String externalCode, String failReason) {
        return PushDeliveryResult.builder()
                .success(false)
                .retryable(true)
                .externalCode(externalCode)
                .failReason(failReason)
                .build();
    }

}
