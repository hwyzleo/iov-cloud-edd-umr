package net.hwyz.iov.cloud.edd.umr.service.domain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * 消息分类领域对象。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MessageCategoryDo {

    /** 主键 **/
    private Long id;
    /** 分类代码（创建后不可改） **/
    private String code;
    /** 分类名称 **/
    private String name;
    /** 排序（小在前） **/
    private Integer sort;
    /** 备注 **/
    private String description;
    /** 记录版本 **/
    private Integer rowVersion;
    /** 记录是否有效 **/
    private Boolean rowValid;
    /** 创建时间 **/
    private Instant createTime;
    /** 创建者 **/
    private String createBy;
    /** 修改时间 **/
    private Instant modifyTime;
    /** 修改者 **/
    private String modifyBy;

}
