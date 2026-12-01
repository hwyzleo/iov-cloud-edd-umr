package net.hwyz.iov.cloud.edd.umr.api.service;

import jakarta.validation.Valid;
import net.hwyz.iov.cloud.edd.umr.api.fallback.PushServiceFallbackFactory;
import net.hwyz.iov.cloud.edd.umr.api.vo.request.SingleMobilePushRequest;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * 推送相关服务接口
 *
 * @author hwyz_leo
 */
@FeignClient(contextId = "pushService", value = "edd-umr", path = "/service/push", fallbackFactory = PushServiceFallbackFactory.class)
public interface PushService {

    /**
     * 向单个手机端推送消息
     *
     * @param request 单个手机推送请求
     */
    @PostMapping("/singleMobile")
    void pushMobile(@RequestBody @Valid SingleMobilePushRequest request);

}
