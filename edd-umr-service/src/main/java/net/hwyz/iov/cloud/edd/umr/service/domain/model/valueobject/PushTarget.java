package net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 账号设备推送目标（CIAM 事实源的内存投影）。
 * <p>
 * {@code pushToken} 为敏感值：仅允许存在于单次调用内存与 CIAM 失效请求体，
 * 禁止写入日志、审计、指标与数据库。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PushTarget {

    /**
     * 设备业务唯一标识
     */
    private String deviceId;
    /**
     * 客户端类型（本契约固定 MOBILE）
     */
    private String clientType;
    /**
     * 推送 token 明文（敏感值）
     */
    private String pushToken;
    /**
     * 推送通道：JPUSH/APNS/FCM/HMS/XIAOMI/OPPO/VIVO/HONOR
     */
    private String channel;

}
