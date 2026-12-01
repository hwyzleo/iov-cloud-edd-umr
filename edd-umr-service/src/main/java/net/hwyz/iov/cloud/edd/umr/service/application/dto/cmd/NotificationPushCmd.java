package net.hwyz.iov.cloud.edd.umr.service.application.dto.cmd;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

/**
 * 远程操作结果触达命令。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationPushCmd {

    /** 业务操作ID **/
    private String operationId;
    /** 目标账号ID **/
    private String accountId;
    /** 车辆识别码（可空） **/
    private String vin;
    /** 终态 **/
    private String state;
    /** 业务发生时间 **/
    private String occurredAt;
    /** 契约外残留模板代码 **/
    private String residualTemplateCode;
    /** 契约外未知字段 **/
    private Map<String, Object> unknownFields;

}
