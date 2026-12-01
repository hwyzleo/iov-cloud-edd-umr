package net.hwyz.iov.cloud.edd.umr.api.fallback;

import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.edd.umr.api.service.PushService;
import net.hwyz.iov.cloud.edd.umr.api.vo.request.SingleMobilePushRequest;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

/**
 * 推送相关服务接入回退处理
 *
 * @author hwyz_leo
 */
@Slf4j
@Component
public class PushServiceFallbackFactory implements FallbackFactory<PushService> {

    @Override
    public PushService create(Throwable throwable) {
        return new PushService() {

            @Override
            public void pushMobile(SingleMobilePushRequest request) {
                log.error("推送服务向单个手机端推送消息失败", throwable);
            }

        };
    }

}
