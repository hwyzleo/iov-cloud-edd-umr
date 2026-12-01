package net.hwyz.iov.cloud.edd.umr.service.infrastructure.persistence.po;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;
import net.hwyz.iov.cloud.framework.mysql.po.BasePo;

import java.util.Date;

/**
 * 推送投递记录表数据对象。
 *
 * @author hwyz_leo
 */
@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@TableName("tb_push_record")
public class PushRecordPo extends BasePo {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @TableField("operation_id")
    private String operationId;

    @TableField("event_type")
    private String eventType;

    @TableField("target_account_id")
    private String targetAccountId;

    @TableField("biz_key")
    private String bizKey;

    @TableField("template_code")
    private String templateCode;

    @TableField("vin_masked")
    private String vinMasked;

    @TableField("vin_hash")
    private String vinHash;

    @TableField("push_state")
    private String pushState;

    @TableField("retry_count")
    private Integer retryCount;

    @TableField("next_retry_time")
    private Date nextRetryTime;

    @TableField("external_code")
    private String externalCode;

    @TableField("external_msg_id")
    private String externalMsgId;

    @TableField("fail_reason")
    private String failReason;

    @TableField("extras_digest")
    private String extrasDigest;

    @TableField("extras_keys")
    private String extrasKeys;

    @TableField("occurred_at")
    private Date occurredAt;

    @TableField("retention_days")
    private Integer retentionDays;

    @TableField("expire_time")
    private Date expireTime;

    @TableField("sent_time")
    private Date sentTime;

    @TableField("finish_time")
    private Date finishTime;

}
