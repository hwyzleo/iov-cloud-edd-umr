package net.hwyz.iov.cloud.edd.umr.service.adapter.web.vo;

import lombok.Data;

/**
 * MPT 消息分类分页查询 VO。
 *
 * @author hwyz_leo
 */
@Data
public class MptMessageCategoryQueryVo {

    private String code;
    private String name;
    /** 是否有效，默认 1 **/
    private Integer rowValid;

    public Integer effectiveRowValid() {
        return rowValid == null ? 1 : rowValid;
    }

}
