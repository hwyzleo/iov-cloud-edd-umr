package net.hwyz.iov.cloud.edd.umr.api.fallback;

import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.edd.umr.api.service.MessageService;
import net.hwyz.iov.cloud.edd.umr.api.vo.request.MessageSendRequest;
import net.hwyz.iov.cloud.edd.umr.api.vo.result.MessageSendResponse;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

/**
 * 消息中心站内信发送服务降级处理。
 * <p>
 * 降级日志不输出请求体（可能包含账号标识），仅输出异常类型。
 *
 * @author hwyz_leo
 */
@Slf4j
@Component
public class MessageServiceFallbackFactory implements FallbackFactory<MessageService> {

    @Override
    public MessageService create(Throwable throwable) {
        return new MessageService() {

            @Override
            public MessageSendResponse send(MessageSendRequest request) {
                log.error("[UMR] 消息中心站内信发送调用失败，进入降级: {}",
                        throwable == null ? "unknown" : throwable.getClass().getSimpleName());
                return MessageSendResponse.builder()
                        .acceptedCount(0)
                        .skippedCount(request == null || request.getAccountIds() == null
                                ? 0 : request.getAccountIds().size())
                        .build();
            }

        };
    }

}
