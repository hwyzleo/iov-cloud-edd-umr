package net.hwyz.iov.cloud.edd.umr.service.application.dto.query;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 模板分页查询条件。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TemplateQuery {

    private String code;
    private String name;
    private String type;
    private Integer rowValid;

}
