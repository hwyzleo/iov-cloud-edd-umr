package net.hwyz.iov.cloud.edd.umr.service.infrastructure.persistence.po;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * APP 消息列表/详情投影数据对象。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MessageInboxItemPo {

    private Long recipientId;
    private Long messageId;
    private String categoryCode;
    private String categoryName;
    private String title;
    private String content;
    private Date publishTime;
    private Date readTime;
    private String deepLink;
    private String bizParams;

}
