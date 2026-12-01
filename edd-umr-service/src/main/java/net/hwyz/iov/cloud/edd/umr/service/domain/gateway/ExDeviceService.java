package net.hwyz.iov.cloud.edd.umr.service.domain.gateway;

import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.PushTarget;

import java.util.List;

/**
 * 账号设备推送端点外部服务（CIAM 事实源）。
 *
 * @author hwyz_leo
 */
public interface ExDeviceService {

    /**
     * 查询账号全部有效手机端推送目标；无匹配返回空列表而非 null。
     *
     * @param userId 用户业务唯一标识（与 accountId 相同）
     * @return 推送目标列表
     */
    List<PushTarget> getPushTargets(String userId);

    /**
     * 回写推送端点失效（条件清除，幂等）。
     *
     * @param deviceId  设备业务唯一标识
     * @param pushToken 判定失效的推送 token（敏感值，不入日志）
     * @param reason    通道原因码
     */
    void invalidatePushTarget(String deviceId, String pushToken, String reason);

}
