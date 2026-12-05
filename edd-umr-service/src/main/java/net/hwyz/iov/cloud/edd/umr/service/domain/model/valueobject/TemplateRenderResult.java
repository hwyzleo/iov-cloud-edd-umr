package net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 模板渲染结果（标题 + 正文）。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TemplateRenderResult {

    /** 渲染后标题 **/
    private String title;
    /** 渲染后正文 **/
    private String content;

}
