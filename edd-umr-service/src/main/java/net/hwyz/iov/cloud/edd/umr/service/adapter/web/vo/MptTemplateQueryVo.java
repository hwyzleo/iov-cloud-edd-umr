package net.hwyz.iov.cloud.edd.umr.service.adapter.web.vo;

import lombok.Data;

/**
 * MPT 模板分页查询 VO。
 *
 * @author hwyz_leo
 */
@Data
public class MptTemplateQueryVo {

    private String code;
    private String name;
    private String type;
    /** 是否有效，默认 1 **/
    private Integer rowValid;

    public Integer effectiveRowValid() {
        return rowValid == null ? 1 : rowValid;
    }

}
