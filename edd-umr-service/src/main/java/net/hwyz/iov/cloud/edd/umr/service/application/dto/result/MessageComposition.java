package net.hwyz.iov.cloud.edd.umr.service.application.dto.result;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

/**
 * 消息合成结果（分类/模板/渲染/跳转参数/push 模板校验通过后的字段）。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MessageComposition {

    private String categoryCode;
    private String templateCode;
    private String title;
    private String content;
    private String deepLink;
    private Map<String, Object> bizParams;
    private boolean pushEnabled;
    private String pushTemplateCode;

}
