package net.hwyz.iov.cloud.edd.umr.service.adapter.web.controller.service;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.edd.umr.api.vo.request.SingleMobilePushRequest;
import net.hwyz.iov.cloud.edd.umr.service.application.dto.cmd.LegacyPushCmd;
import net.hwyz.iov.cloud.edd.umr.service.application.service.PushAppService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 推送相关服务接口实现类
 *
 * @author hwyz_leo
 */
@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping(value = "/service/push")
public class PushServiceController {

    private final PushAppService pushAppService;

    /**
     * 向单个手机端推送消息
     *
     * @param request 单个手机推送请求
     */
    @PostMapping("/singleMobile")
    public void pushMobile(@RequestBody @Valid SingleMobilePushRequest request) {
        log.info("向账号[{}]手机推送消息模板[{}]", request.getAccountId(), request.getMsgTemplateCode());
        pushAppService.pushSingleMobile(LegacyPushCmd.builder()
                .accountId(request.getAccountId())
                .msgTemplateCode(request.getMsgTemplateCode())
                .extras(request.getExtras())
                .bizKey(request.getBizKey())
                .eventType(request.getEventType())
                .build());
    }

}
