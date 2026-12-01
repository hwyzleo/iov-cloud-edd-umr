package net.hwyz.iov.cloud.edd.umr.service.domain.gateway;

import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.MessageVo;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.NotificationVo;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.PushDeliveryResult;

/**
 * 外部手机推送相关服务（本期仅 JPUSH 实际投递）。
 *
 * @author hwyz_leo
 */
public interface ExMpPushService {

    /**
     * 向单个推送 token 投递一条消息，并返回分类结果。
     *
     * @param pushToken    推送 token（敏感值，禁止落日志）
     * @param notification 通知（可空）
     * @param message      自定义消息（可空）
     * @return 单设备投递分类结果
     */
    PushDeliveryResult push(String pushToken, NotificationVo notification, MessageVo message);

}
