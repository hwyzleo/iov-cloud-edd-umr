package net.hwyz.iov.cloud.edd.umr.service.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.PushState;

import java.time.Instant;

/**
 * 推送投递记录领域对象（账号级）。
 * <p>
 * 不保存 VIN 明文、pushToken、extras 原文或 HMAC 密钥；时间均为 UTC Instant。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PushRecordDo {

    /** 主键 **/
    private Long id;
    /** 业务幂等键1 **/
    private String operationId;
    /** 业务幂等键2 **/
    private String eventType;
    /** 业务幂等键3 **/
    private String targetAccountId;
    /** 调用方业务键（空串代替 NULL） **/
    private String bizKey;
    /** 模板代码 **/
    private String templateCode;
    /** VIN 掩码 **/
    private String vinMasked;
    /** VIN HMAC-SHA256 **/
    private String vinHash;
    /** 投递状态 **/
    private PushState pushState;
    /** 已发起重试次数 **/
    private int retryCount;
    /** 下次重试时间 **/
    private Instant nextRetryTime;
    /** 外部结果码 **/
    private String externalCode;
    /** 外部消息标识 **/
    private String externalMsgId;
    /** 稳定失败原因 **/
    private String failReason;
    /** extras 规范化摘要 **/
    private String extrasDigest;
    /** extras 白名单键名 **/
    private String extrasKeys;
    /** 业务发生时间 **/
    private Instant occurredAt;
    /** 保留天数 **/
    private int retentionDays;
    /** 到期时间 **/
    private Instant expireTime;
    /** 成功时间 **/
    private Instant sentTime;
    /** 终态时间 **/
    private Instant finishTime;
    /** 备注 **/
    private String description;
    /** 创建时间 **/
    private Instant createTime;
    /** 创建者 **/
    private String createBy;
    /** 修改时间 **/
    private Instant modifyTime;
    /** 修改者 **/
    private String modifyBy;
    /** 记录版本 **/
    private int rowVersion;
    /** 记录是否有效 **/
    private boolean rowValid;

}
