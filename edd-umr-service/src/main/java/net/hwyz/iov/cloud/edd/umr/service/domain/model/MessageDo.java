package net.hwyz.iov.cloud.edd.umr.service.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.MessageSource;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.MessageState;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.MessageTargetType;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * 消息主体领域对象。
 * <p>
 * 标题/正文为渲染后文本；不保存模板变量原文之外的敏感内容。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MessageDo {

    /** 主键 **/
    private Long id;
    /** 分类代码 **/
    private String categoryCode;
    /** 标题（渲染后） **/
    private String title;
    /** 正文（渲染后） **/
    private String content;
    /** 来源 MC 模板代码 **/
    private String templateCode;
    /** 来源 **/
    private MessageSource source;
    /** 目标类型 **/
    private MessageTargetType targetType;
    /** target_type=LIST 时的账号数组 **/
    private List<String> targetAccountIds;
    /** 跳转链接 **/
    private String deepLink;
    /** 业务跳转参数（白名单键） **/
    private Map<String, Object> bizParams;
    /** 调用方业务键 **/
    private String bizKey;
    /** 消息状态 **/
    private MessageState messageState;
    /** 发布时间 **/
    private Instant publishTime;
    /** 撤回时间 **/
    private Instant revokeTime;
    /** 过期时间 **/
    private Instant expireTime;
    /** 是否触发推送 **/
    private boolean pushEnabled;
    /** 推送模板代码 **/
    private String pushTemplateCode;
    /** 记录版本 **/
    private Integer rowVersion;
    /** 记录是否有效 **/
    private Boolean rowValid;
    /** 创建时间 **/
    private Instant createTime;
    /** 创建者 **/
    private String createBy;
    /** 修改时间 **/
    private Instant modifyTime;
    /** 修改者 **/
    private String modifyBy;

}
