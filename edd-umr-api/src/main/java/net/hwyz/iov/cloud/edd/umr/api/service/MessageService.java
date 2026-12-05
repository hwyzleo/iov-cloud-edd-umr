package net.hwyz.iov.cloud.edd.umr.api.service;

import net.hwyz.iov.cloud.edd.umr.api.fallback.MessageServiceFallbackFactory;
import net.hwyz.iov.cloud.edd.umr.api.vo.request.MessageSendRequest;
import net.hwyz.iov.cloud.edd.umr.api.vo.result.MessageSendResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * 消息中心站内信发送服务接口（内部契约）。
 *
 * @author hwyz_leo
 */
@FeignClient(contextId = "messageService", value = "edd-umr",
        path = "/api/service/message/v1", fallbackFactory = MessageServiceFallbackFactory.class)
public interface MessageService {

    /**
     * 按账号定向发送站内信（可选同时触发推送）。
     *
     * @param request 站内信发送请求
     * @return 受理统计；2xx 仅表示消息已受理
     */
    @PostMapping("/send")
    MessageSendResponse send(@RequestBody MessageSendRequest request);

}
