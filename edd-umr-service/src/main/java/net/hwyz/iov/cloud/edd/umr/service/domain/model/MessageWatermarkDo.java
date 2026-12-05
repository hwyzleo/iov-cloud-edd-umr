package net.hwyz.iov.cloud.edd.umr.service.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * 全员公告物化水位领域对象（按账号唯一）。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MessageWatermarkDo {

    /** 主键 **/
    private Long id;
    /** 账号 **/
    private String accountId;
    /** 已物化的最大 publish_time **/
    private Instant watermark;
    /** 记录版本 **/
    private Integer rowVersion;
    /** 创建时间 **/
    private Instant createTime;
    /** 修改时间 **/
    private Instant modifyTime;

}
