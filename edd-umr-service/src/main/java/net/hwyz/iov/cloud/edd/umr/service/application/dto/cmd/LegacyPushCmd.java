package net.hwyz.iov.cloud.edd.umr.service.application.dto.cmd;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

/**
 * 旧入口单手机推送命令。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LegacyPushCmd {

    /** 账号ID **/
    private String accountId;
    /** 消息模板代码 **/
    private String msgTemplateCode;
    /** 模板参数变量 **/
    private Map<String, Object> extras;
    /** 调用方业务键（可选） **/
    private String bizKey;
    /** 结果事件类型（可选） **/
    private String eventType;

}
