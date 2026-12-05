package net.hwyz.iov.cloud.edd.umr.service.application.dto.cmd;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

/**
 * 内部契约：站内信定向发送命令。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MessageSendCmd {

    /** 分类代码 **/
    private String categoryCode;
    /** MC 模板代码 **/
    private String templateCode;
    /** 目标账号列表 **/
    private List<String> accountIds;
    /** 模板变量 **/
    private Map<String, Object> params;
    /** 跳转链接 **/
    private String deepLink;
    /** 业务跳转参数 **/
    private Map<String, Object> bizParams;
    /** 调用方业务键 **/
    private String bizKey;
    /** 是否触发推送 **/
    private boolean pushEnabled;
    /** 推送模板代码（type=MP） **/
    private String pushTemplateCode;

}
