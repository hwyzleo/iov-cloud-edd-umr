package net.hwyz.iov.cloud.edd.umr.service.adapter.web.controller.service;

import cn.hutool.core.util.StrUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.edd.umr.api.vo.request.NotificationPushRequest;
import net.hwyz.iov.cloud.edd.umr.service.application.dto.cmd.NotificationPushCmd;
import net.hwyz.iov.cloud.edd.umr.service.application.service.PushAppService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 远程操作结果触达冻结契约入口。
 * <p>
 * 2xx 仅表示已受理，不表示已送达；参数/语义错误由框架机器面返回 4xx。
 *
 * @author hwyz_leo
 */
@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/service/notification/v1")
public class NotificationPushController {

    private final PushAppService pushAppService;

    /**
     * 受理远程操作结果。
     *
     * @param request 冻结契约请求
     */
    @PostMapping("/push")
    public void push(@RequestBody NotificationPushRequest request) {
        log.info("受理远程操作结果 operationId={} state={}", request.getOperationId(), request.getState());
        pushAppService.pushNotification(NotificationPushCmd.builder()
                .operationId(request.getOperationId())
                .accountId(request.getAccountId())
                .vin(request.getVin())
                .state(request.getState())
                .occurredAt(request.getOccurredAt())
                .residualTemplateCode(StrUtil.isNotBlank(request.getTemplateCode())
                        ? request.getTemplateCode() : request.getMsgTemplateCode())
                .unknownFields(request.getUnknownFields())
                .build());
    }

}
