package net.hwyz.iov.cloud.edd.umr.service.domain.query;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.MessageSource;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.MessageState;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.MessageTargetType;

import java.time.Instant;

/**
 * MPT 消息分页查询条件。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MessageQuery {

    /** 分类代码 **/
    private String categoryCode;
    /** 模板代码 **/
    private String templateCode;
    /** 消息状态 **/
    private MessageState state;
    /** 来源 **/
    private MessageSource source;
    /** 标题（模糊） **/
    private String title;
    /** 目标类型 **/
    private MessageTargetType targetType;
    /** 调用方业务键 **/
    private String bizKey;
    /** 发布开始时间 **/
    private Instant beginTime;
    /** 发布结束时间 **/
    private Instant endTime;
    /** 记录是否有效 **/
    private Integer rowValid;

}
