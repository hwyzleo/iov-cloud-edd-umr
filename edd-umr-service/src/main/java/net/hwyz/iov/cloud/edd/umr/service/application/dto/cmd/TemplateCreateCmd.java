package net.hwyz.iov.cloud.edd.umr.service.application.dto.cmd;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 新增模板命令。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TemplateCreateCmd {

    private String name;
    private String code;
    private String type;
    private String msgTitle;
    private String msgContent;
    private JsonNode msgConfig;
    private String description;
    /** 操作员 **/
    private String operator;

}
