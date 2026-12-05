package net.hwyz.iov.cloud.edd.umr.service.infrastructure.persistence.po;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * 全员公告物化水位表数据对象。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MessageWatermarkPo {

    private Long id;
    private String accountId;
    private Date watermark;
    private Integer rowVersion;
    private Date createTime;
    private Date modifyTime;

}
