package net.hwyz.iov.cloud.edd.umr.service.infrastructure.persistence.po;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * MPT 发送记录投影数据对象。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MessageRecordItemPo {

    private Long id;
    private Long messageId;
    private String accountId;
    private String categoryCode;
    private String categoryName;
    private String title;
    private String messageState;
    private Date publishTime;
    private Date expireTime;
    private Date readTime;
    private Long pushRecordId;
    private Date createTime;
    private Boolean rowValid;

}
