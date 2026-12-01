package net.hwyz.iov.cloud.edd.umr.api.fallback;

import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.edd.umr.api.service.NotificationPushService;
import net.hwyz.iov.cloud.edd.umr.api.vo.request.NotificationPushRequest;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

/**
 * 远程操作结果触达服务降级处理。
 * <p>
 * 降级日志不输出请求体（可能包含 VIN/账号标识），仅输出异常类型。
 *
 * @author hwyz_leo
 */
@Slf4j
@Component
public class NotificationPushServiceFallbackFactory implements FallbackFactory<NotificationPushService> {

    @Override
    public NotificationPushService create(Throwable throwable) {
        return new NotificationPushService() {

            @Override
            public void push(NotificationPushRequest request) {
                log.error("[UMR] 远程操作结果触达调用失败，进入降级: {}",
                        throwable == null ? "unknown" : throwable.getClass().getSimpleName());
            }

        };
    }

}
