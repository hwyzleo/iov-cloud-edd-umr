package net.hwyz.iov.cloud.edd.umr.service.domain.query;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * MPT 发送记录分页查询条件（条件下沉 SQL）。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MessageRecordQuery {

    /** 消息主体 id **/
    private Long messageId;
    /** 收件账号 **/
    private String accountId;
    /** 分类代码 **/
    private String categoryCode;
    /** 已读状态：READ/UNREAD（空为全部） **/
    private String readState;
    /** 发布时间开始 **/
    private Instant beginTime;
    /** 发布时间结束 **/
    private Instant endTime;
    /** 收件箱记录是否有效（默认 1） **/
    private Integer rowValid;

}
