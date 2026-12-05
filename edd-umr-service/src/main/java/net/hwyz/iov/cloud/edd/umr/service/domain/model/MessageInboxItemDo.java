package net.hwyz.iov.cloud.edd.umr.service.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.Map;

/**
 * APP 消息列表/详情视图（收件箱 + 消息主体联合投影）。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MessageInboxItemDo {

    /** 收件箱记录主键 **/
    private Long id;
    /** 消息主体 id **/
    private Long messageId;
    /** 分类代码 **/
    private String categoryCode;
    /** 分类名称 **/
    private String categoryName;
    /** 标题 **/
    private String title;
    /** 正文 **/
    private String content;
    /** 发布时间 **/
    private Instant publishTime;
    /** 已读时间 **/
    private Instant readTime;
    /** 跳转链接 **/
    private String deepLink;
    /** 业务跳转参数（白名单键） **/
    private Map<String, Object> bizParams;

}
