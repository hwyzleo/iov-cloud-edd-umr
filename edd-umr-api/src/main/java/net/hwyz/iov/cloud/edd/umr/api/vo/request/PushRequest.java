package net.hwyz.iov.cloud.edd.umr.api.vo.request;

import jakarta.validation.constraints.NotEmpty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

import java.util.Map;

/**
 * 推送请求
 *
 * @author hwyz_leo
 */
@Data
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
public class PushRequest {

    /**
     * 消息模板代码
     */
    @NotEmpty(message = "消息模板不允许为空")
    private String msgTemplateCode;
    /**
     * 模板参数变量
     */
    private Map<String, Object> extras;
    /**
     * 调用方业务键（可选）
     * <p>
     * 与 {@link #eventType} 同时提供时才启用投递记录与重试；缺任一项保持基线行为。
     */
    private String bizKey;
    /**
     * 结果事件类型（可选）
     * <p>
     * 与 {@link #bizKey} 同时提供时才启用投递记录与重试；缺任一项保持基线行为。
     */
    private String eventType;

}
