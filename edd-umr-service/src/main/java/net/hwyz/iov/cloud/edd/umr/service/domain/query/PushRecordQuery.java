package net.hwyz.iov.cloud.edd.umr.service.domain.query;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.PushState;

import java.time.Instant;

/**
 * MPT 投递记录分页查询条件（全部条件下沉 SQL）。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PushRecordQuery {

    /** 业务幂等键1 **/
    private String operationId;
    /** 目标账号ID **/
    private String accountId;
    /** 投递状态 **/
    private PushState state;
    /** 事件类型 **/
    private String eventType;
    /** 调用方业务键 **/
    private String bizKey;
    /** 受理时间起（含） **/
    private Instant beginTime;
    /** 受理时间止（含） **/
    private Instant endTime;

}
