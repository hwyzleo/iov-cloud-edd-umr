package net.hwyz.iov.cloud.edd.umr.service.adapter.web.vo;

import lombok.Data;

import java.time.Instant;

/**
 * MPT 投递记录 VO（敏感字段白名单）。
 *
 * @author hwyz_leo
 */
@Data
public class MptPushRecordVo {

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
