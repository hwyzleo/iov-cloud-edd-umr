package net.hwyz.iov.cloud.edd.umr.service.domain.model.service;

import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.PushTarget;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * 默认多设备策略：全部有效 MOBILE 设备。
 * <p>
 * 仅过滤 clientType=MOBILE、deviceId 非空、pushToken 非空；通道过滤与跳过日志由投递编排处理。
 *
 * @author hwyz_leo
 */
@Component
public class AllValidMobilePushTargetSelectionPolicy implements PushTargetSelectionPolicy {

    /** 手机端客户端类型 **/
    public static final String MOBILE = "MOBILE";

    @Override
    public List<PushTarget> select(List<PushTarget> targets) {
        List<PushTarget> selected = new ArrayList<>();
        if (targets == null) {
            return selected;
        }
        for (PushTarget target : targets) {
            if (target == null) {
                continue;
            }
            if (!MOBILE.equalsIgnoreCase(target.getClientType())) {
                continue;
            }
            if (target.getDeviceId() == null || target.getDeviceId().isBlank()) {
                continue;
            }
            if (target.getPushToken() == null || target.getPushToken().isBlank()) {
                continue;
            }
            selected.add(target);
        }
        return selected;
    }

}
