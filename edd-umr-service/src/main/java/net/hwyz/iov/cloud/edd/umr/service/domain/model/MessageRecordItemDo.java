package net.hwyz.iov.cloud.edd.umr.service.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * MPT 发送记录视图（收件箱 + 消息主体联合投影，白名单字段）。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MessageRecordItemDo {

    /** 收件箱记录主键 **/
    private Long id;
    /** 消息主体 id **/
    private Long messageId;
    /** 收件账号 **/
    private String accountId;
    /** 分类代码 **/
    private String categoryCode;
    /** 分类名称 **/
    private String categoryName;
    /** 标题 **/
    private String title;
    /** 消息状态 **/
    private String messageState;
    /** 发布时间 **/
    private Instant publishTime;
    /** 过期时间 **/
    private Instant expireTime;
    /** 已读时间 **/
    private Instant readTime;
    /** 关联投递记录 id **/
    private Long pushRecordId;
    /** 收件箱记录创建时间 **/
    private Instant createTime;
    /** 收件箱记录是否有效 **/
    private Boolean rowValid;

}
