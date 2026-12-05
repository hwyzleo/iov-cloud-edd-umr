package net.hwyz.iov.cloud.edd.umr.service.application.dto.cmd;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * MPT 消息分类新增/修改命令。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MessageCategoryCmd {

    /** 主键（修改时必填） **/
    private Long id;
    /** 分类代码 **/
    private String code;
    /** 分类名称 **/
    private String name;
    /** 排序 **/
    private Integer sort;
    /** 备注 **/
    private String description;
    /** 记录版本（修改时必填） **/
    private Integer rowVersion;
    /** 操作员 **/
    private String operator;

}
