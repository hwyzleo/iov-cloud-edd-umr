package net.hwyz.iov.cloud.edd.umr.service.application.dto.cmd;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

/**
 * MPT 消息新增/修改命令。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MessageMgmtCmd {

    /** 主键（修改时必填） **/
    private Long id;
    /** 分类代码 **/
    private String categoryCode;
    /** MC 模板代码 **/
    private String templateCode;
    /** 模板变量 **/
    private Map<String, Object> params;
    /** 跳转链接 **/
    private String deepLink;
    /** 业务跳转参数 **/
    private Map<String, Object> bizParams;
    /** 目标类型 ALL/LIST **/
    private String targetType;
    /** 指定账号列表（targetType=LIST） **/
    private List<String> targetAccountIds;
    /** 有效期天数（可空，默认配置值） **/
    private Integer ttlDays;
    /** 是否触发推送 **/
    private boolean pushEnabled;
    /** 推送模板代码（type=MP） **/
    private String pushTemplateCode;
    /** 调用方业务键 **/
    private String bizKey;
    /** 记录版本（修改时必填） **/
    private Integer rowVersion;
    /** 操作员 **/
    private String operator;

}
