package net.hwyz.iov.cloud.edd.umr.service.application.dto.result;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * MPT 投递记录查询结果（敏感字段白名单）。
 * <p>
 * 不包含 vin_hash、VIN 明文、pushToken 与 extras 原文。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PushRecordResult {

    private Long id;
    private String operationId;
    private String eventType;
    private String accountId;
    private String bizKey;
    private String templateCode;
    private String state;
    private Integer retryCount;
    private Instant nextRetryTime;
    private String externalCode;
    private String externalMsgId;
    private String failReason;
    private Instant occurredAt;
    private Instant createTime;
    private Instant sentTime;
    private Instant finishTime;
    private Instant expireTime;
    private String vinMasked;

}
