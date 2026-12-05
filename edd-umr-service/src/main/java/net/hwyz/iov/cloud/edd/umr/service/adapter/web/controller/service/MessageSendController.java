package net.hwyz.iov.cloud.edd.umr.service.adapter.web.controller.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.edd.umr.api.vo.request.MessageSendRequest;
import net.hwyz.iov.cloud.edd.umr.api.vo.result.MessageSendResponse;
import net.hwyz.iov.cloud.edd.umr.service.application.dto.cmd.MessageSendCmd;
import net.hwyz.iov.cloud.edd.umr.service.application.dto.result.MessageSendResult;
import net.hwyz.iov.cloud.edd.umr.service.application.service.MessageSendAppService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 消息中心站内信内部契约入口。
 * <p>
 * 2xx 仅表示消息已受理，不表示推送已送达；参数/语义错误由框架机器面返回 4xx。
 *
 * @author hwyz_leo
 */
@Slf4j
@RestController
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "umr.message", name = "enabled", havingValue = "true", matchIfMissing = true)
@RequestMapping("/api/service/message/v1")
public class MessageSendController {

    private final MessageSendAppService messageSendAppService;

    /**
     * 按账号定向发送站内信（可选同时触发推送）。
     *
     * @param request 发送请求
     * @return 受理统计
     */
    @PostMapping("/send")
    public MessageSendResponse send(@RequestBody MessageSendRequest request) {
        MessageSendRequest.Push push = request.getPush();
        log.info("受理消息中心站内信发送 categoryCode={} templateCode={} accounts={} pushEnabled={}",
                request.getCategoryCode(), request.getTemplateCode(),
                request.getAccountIds() == null ? 0 : request.getAccountIds().size(),
                push != null && Boolean.TRUE.equals(push.getEnabled()));
        MessageSendResult result = messageSendAppService.send(MessageSendCmd.builder()
                .categoryCode(request.getCategoryCode())
                .templateCode(request.getTemplateCode())
                .accountIds(request.getAccountIds())
                .params(request.getParams())
                .deepLink(request.getDeepLink())
                .bizParams(request.getBizParams())
                .bizKey(request.getBizKey())
                .pushEnabled(push != null && Boolean.TRUE.equals(push.getEnabled()))
                .pushTemplateCode(push == null ? null : push.getTemplateCode())
                .build());
        return MessageSendResponse.builder()
                .acceptedCount(result.getAcceptedCount())
                .skippedCount(result.getSkippedCount())
                .build();
    }

}
