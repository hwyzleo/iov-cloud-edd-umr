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
 * 消息主体表数据对象。
 *
 * @author hwyz_leo
 */
@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@TableName("tb_message")
public class MessagePo extends BasePo {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @TableField("category_code")
    private String categoryCode;

    @TableField("title")
    private String title;

    @TableField("content")
    private String content;

    @TableField("template_code")
    private String templateCode;

    @TableField("source")
    private String source;

    @TableField("target_type")
    private String targetType;

    @TableField("target_account_ids")
    private String targetAccountIds;

    @TableField("deep_link")
    private String deepLink;

    @TableField("biz_params")
    private String bizParams;

    @TableField("biz_key")
    private String bizKey;

    @TableField("message_state")
    private String messageState;

    @TableField("publish_time")
    private Date publishTime;

    @TableField("revoke_time")
    private Date revokeTime;

    @TableField("expire_time")
    private Date expireTime;

    @TableField("push_enabled")
    private Boolean pushEnabled;

    @TableField("push_template_code")
    private String pushTemplateCode;

}
