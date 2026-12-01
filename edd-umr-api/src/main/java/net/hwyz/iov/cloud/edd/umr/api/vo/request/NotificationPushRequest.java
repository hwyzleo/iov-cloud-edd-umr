package net.hwyz.iov.cloud.edd.umr.api.vo.request;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 远程操作结果触达请求（冻结契约）。
 * <p>
 * 契约 body 仅包含 operationId/accountId/vin/state/occurredAt，模板恒由 state 推导。
 * 契约外残留的 templateCode/msgTemplateCode 字段仅用于忽略并告警，不参与任何决策；
 * 其他未知字段按 fail-closed 拒绝。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationPushRequest {

    /**
     * 业务操作ID（幂等键）
     */
    private String operationId;
    /**
     * 目标账号ID（直接作为 CIAM userId）
     */
    private String accountId;
    /**
     * 车辆识别码（可选，仅派生掩码与哈希，不落明文）
     */
    private String vin;
    /**
     * 终态：SUCCEEDED/PARTIAL/FAILED/TIMED_OUT
     */
    private String state;
    /**
     * 业务发生时间：ISO-8601 UTC 带 Z
     */
    private String occurredAt;
    /**
     * 契约外残留字段（调用方未升级），仅忽略并告警
     */
    private String templateCode;
    /**
     * 契约外残留字段（调用方未升级），仅忽略并告警
     */
    private String msgTemplateCode;

    /**
     * 契约外未知字段；非空即按 fail-closed 拒绝
     */
    @JsonIgnore
    @Builder.Default
    private Map<String, Object> unknownFields = new LinkedHashMap<>();

    @JsonAnySetter
    public void putUnknownField(String name, Object value) {
        if (unknownFields == null) {
            unknownFields = new LinkedHashMap<>();
        }
        unknownFields.put(name, value);
    }

}
