package net.hwyz.iov.cloud.edd.umr.service.adapter.web.vo;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.Data;

/**
 * MPT 模板管理 VO。
 *
 * @author hwyz_leo
 */
@Data
public class MptTemplateVo {

    private Long id;
    private String name;
    private String code;
    private String type;
    private String msgTitle;
    private String msgContent;
    private JsonNode msgConfig;
    private String description;
    private Integer rowVersion;
    private Boolean rowValid;

}
