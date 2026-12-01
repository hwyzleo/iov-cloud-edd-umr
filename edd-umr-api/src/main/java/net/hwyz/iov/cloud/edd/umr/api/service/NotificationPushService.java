package net.hwyz.iov.cloud.edd.umr.api.service;

import net.hwyz.iov.cloud.edd.umr.api.fallback.NotificationPushServiceFallbackFactory;
import net.hwyz.iov.cloud.edd.umr.api.vo.request.NotificationPushRequest;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * 远程操作结果触达服务接口（冻结契约）。
 *
 * @author hwyz_leo
 */
@FeignClient(contextId = "notificationPushService", value = "edd-umr",
        path = "/api/service/notification/v1", fallbackFactory = NotificationPushServiceFallbackFactory.class)
public interface NotificationPushService {

    /**
     * 受理远程操作结果并异步语义投递（2xx 仅表示已受理，不表示已送达）。
     *
     * @param request 远程操作结果请求
     */
    @PostMapping("/push")
    void push(@RequestBody NotificationPushRequest request);

}
