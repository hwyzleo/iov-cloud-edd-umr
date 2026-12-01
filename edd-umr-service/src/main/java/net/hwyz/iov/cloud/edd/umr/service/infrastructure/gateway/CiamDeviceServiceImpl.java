package net.hwyz.iov.cloud.edd.umr.service.infrastructure.gateway;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.edd.umr.service.domain.gateway.ExDeviceService;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.PushTarget;
import net.hwyz.iov.cloud.sec.ciam.api.service.CiamDeviceService;
import net.hwyz.iov.cloud.sec.ciam.api.vo.PushTargetInvalidateRequest;
import net.hwyz.iov.cloud.sec.ciam.api.vo.PushTargetVo;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * CIAM 设备推送端点外部服务实现。
 * <p>
 * 查询使用 CIAM 已发布 fallback（失败返回空列表）；失效回写使用其 fallback（失败显式抛出）。
 * 日志不输出 pushToken。
 *
 * @author hwyz_leo
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CiamDeviceServiceImpl implements ExDeviceService {

    private final CiamDeviceService ciamDeviceService;

    @Override
    public List<PushTarget> getPushTargets(String userId) {
        List<PushTargetVo> vos = ciamDeviceService.getPushTargets(userId);
        if (vos == null) {
            return List.of();
        }
        List<PushTarget> targets = new ArrayList<>(vos.size());
        for (PushTargetVo vo : vos) {
            if (vo == null) {
                continue;
            }
            targets.add(PushTarget.builder()
                    .deviceId(vo.getDeviceId())
                    .clientType(vo.getClientType())
                    .pushToken(vo.getPushToken())
                    .channel(vo.getChannel())
                    .build());
        }
        return targets;
    }

    @Override
    public void invalidatePushTarget(String deviceId, String pushToken, String reason) {
        ciamDeviceService.invalidatePushTarget(PushTargetInvalidateRequest.builder()
                .deviceId(deviceId)
                .pushToken(pushToken)
                .reason(reason)
                .build());
    }

}
