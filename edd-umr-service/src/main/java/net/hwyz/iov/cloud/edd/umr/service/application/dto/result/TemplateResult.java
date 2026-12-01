package net.hwyz.iov.cloud.edd.umr.service.application.dto.result;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * 模板查询结果。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TemplateResult {

    private Long id;
    private String name;
    private String code;
    private String type;
    private String msgTitle;
    private String msgContent;
    private String msgConfig;
    private String description;
    private Integer rowVersion;
    private Boolean rowValid;
    private Instant createTime;
    private Instant modifyTime;

}
