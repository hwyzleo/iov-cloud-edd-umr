package net.hwyz.iov.cloud.edd.umr.service.application.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.edd.umr.service.domain.gateway.ExDeviceService;
import net.hwyz.iov.cloud.edd.umr.service.domain.gateway.ExMpPushService;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.service.PushTargetSelectionPolicy;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.MessageVo;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.NotificationVo;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.PushDeliveryResult;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.PushDispatchOutcome;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.PushFailReasons;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.PushTarget;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 账号级多设备投递编排。
 * <p>
 * 首次投递逐个尝试全部有效 JPUSH 设备，单设备异常不中断；账号级成功为“至少一台成功”。
 *
 * @author hwyz_leo
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PushDispatchService {

    /** 实际投递通道 **/
    public static final String CHANNEL_JPUSH = "JPUSH";
    /** token 失效回写原因 **/
    private static final String REASON_PUSH_TOKEN_INVALID = "PUSH_TOKEN_INVALID";

    private final ExDeviceService exDeviceService;
    private final ExMpPushService exMpPushService;
    private final PushTargetSelectionPolicy pushTargetSelectionPolicy;

    /**
     * 执行账号级投递。
     *
     * @param accountId    账号ID（CIAM userId）
     * @param notification 通知（可空）
     * @param message      自定义消息（可空）
     * @return 账号级汇总结果
     */
    public PushDispatchOutcome dispatch(String accountId, NotificationVo notification, MessageVo message) {
        List<PushTarget> targets;
        try {
            targets = exDeviceService.getPushTargets(accountId);
        } catch (Exception e) {
            log.warn("CIAM 设备查询显式异常 accountId={} type={}", accountId, e.getClass().getSimpleName());
            return PushDispatchOutcome.accountUnavailable();
        }
        List<PushTarget> selected = pushTargetSelectionPolicy.select(targets);
        if (selected.isEmpty()) {
            log.info("账号[{}]无有效 MOBILE 推送目标", accountId);
            return PushDispatchOutcome.noTarget();
        }
        int attempted = 0;
        int succeeded = 0;
        boolean anyRetryable = false;
        String firstMsgId = null;
        String lastCode = null;
        String lastReason = null;
        for (PushTarget target : selected) {
            if (!CHANNEL_JPUSH.equalsIgnoreCase(target.getChannel())) {
                log.info("账号[{}]设备[{}]通道[{}]跳过: {}",
                        accountId, target.getDeviceId(), target.getChannel(), PushFailReasons.UNSUPPORTED_CHANNEL);
                continue;
            }
            attempted++;
            PushDeliveryResult result;
            try {
                result = exMpPushService.push(target.getPushToken(), notification, message);
            } catch (Exception e) {
                log.warn("账号[{}]设备[{}]投递异常 type={}", accountId, target.getDeviceId(),
                        e.getClass().getSimpleName());
                result = PushDeliveryResult.retryable("IO_ERROR", PushFailReasons.CHANNEL_ERROR);
            }
            if (result == null) {
                result = PushDeliveryResult.retryable("UNKNOWN", PushFailReasons.CHANNEL_ERROR);
            }
            if (result.isSuccess()) {
                succeeded++;
                if (firstMsgId == null) {
                    firstMsgId = result.getExternalMsgId();
                }
                if (result.getExternalCode() != null) {
                    lastCode = result.getExternalCode();
                }
                log.info("账号[{}]设备[{}]投递成功 code={}", accountId, target.getDeviceId(), result.getExternalCode());
            } else {
                if (result.getExternalCode() != null) {
                    lastCode = result.getExternalCode();
                }
                if (result.getFailReason() != null) {
                    lastReason = result.getFailReason();
                }
                anyRetryable = anyRetryable || result.isRetryable();
                log.warn("账号[{}]设备[{}]投递失败 code={} reason={} retryable={}",
                        accountId, target.getDeviceId(), result.getExternalCode(),
                        result.getFailReason(), result.isRetryable());
                if (result.isInvalidToken()) {
                    invalidate(target);
                }
            }
        }
        if (attempted == 0) {
            log.info("账号[{}]无有效 JPUSH 目标", accountId);
            return PushDispatchOutcome.noTarget();
        }
        if (succeeded > 0) {
            return PushDispatchOutcome.builder()
                    .hasValidTarget(true)
                    .delivered(true)
                    .retryable(false)
                    .attempted(attempted)
                    .succeeded(succeeded)
                    .externalMsgId(firstMsgId)
                    .externalCode(lastCode)
                    .build();
        }
        return PushDispatchOutcome.builder()
                .hasValidTarget(true)
                .delivered(false)
                .retryable(anyRetryable)
                .attempted(attempted)
                .succeeded(0)
                .externalCode(lastCode)
                .failReason(lastReason == null ? PushFailReasons.CHANNEL_ERROR : lastReason)
                .build();
    }

    /**
     * 仅明确 token 失效时回写 CIAM；回写失败不伪报成功、不记录 token。
     *
     * @param target 失效设备
     */
    private void invalidate(PushTarget target) {
        try {
            exDeviceService.invalidatePushTarget(target.getDeviceId(), target.getPushToken(), REASON_PUSH_TOKEN_INVALID);
            log.info("设备[{}]推送 token 失效回写 CIAM 完成", target.getDeviceId());
        } catch (Exception e) {
            log.warn("设备[{}]推送 token 失效回写 CIAM 失败 type={}", target.getDeviceId(),
                    e.getClass().getSimpleName());
        }
    }

}
