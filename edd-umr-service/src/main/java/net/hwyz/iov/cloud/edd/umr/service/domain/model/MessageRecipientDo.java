package net.hwyz.iov.cloud.edd.umr.service.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * 消息收件箱（账号维度状态）领域对象。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MessageRecipientDo {

    /** 主键 **/
    private Long id;
    /** 消息主体 id **/
    private Long messageId;
    /** 收件账号 **/
    private String accountId;
    /** 已读时间 **/
    private Instant readTime;
    /** 关联 tb_push_record.id **/
    private Long pushRecordId;
    /** 记录版本 **/
    private Integer rowVersion;
    /** 记录是否有效（0=用户删除） **/
    private Boolean rowValid;
    /** 创建时间 **/
    private Instant createTime;
    /** 修改时间 **/
    private Instant modifyTime;

}
