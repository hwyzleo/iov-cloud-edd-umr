package net.hwyz.iov.cloud.edd.umr.service.adapter.web.vo;

import lombok.Data;

/**
 * MPT 消息分类 VO。
 *
 * @author hwyz_leo
 */
@Data
public class MptMessageCategoryVo {

    private Long id;
    private String code;
    private String name;
    private Integer sort;
    private String description;
    private Integer rowVersion;
    private Boolean rowValid;

}
