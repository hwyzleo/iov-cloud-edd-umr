package net.hwyz.iov.cloud.edd.umr.service.application.dto.result;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * MPT 发送记录结果（白名单字段，不含 pushToken/VIN/params 原文）。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MessageRecordResult {

    private Long id;
    private Long messageId;
    private String accountId;
    private String categoryCode;
    private String categoryName;
    private String title;
    private String messageState;
    private Instant publishTime;
    private Instant expireTime;
    private Instant readTime;
    private Long pushRecordId;
    private Instant createTime;
    private Boolean rowValid;

}
