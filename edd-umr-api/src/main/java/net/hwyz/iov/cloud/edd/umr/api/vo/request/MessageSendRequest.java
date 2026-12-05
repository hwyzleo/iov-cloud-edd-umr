package net.hwyz.iov.cloud.edd.umr.api.vo.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

/**
 * 消息中心站内信发送请求（内部契约）。
 * <p>
 * 不接受调用方直接传入标题/正文原文，正文由 MC 模板 + 白名单 params 渲染生成。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MessageSendRequest {

    /**
     * 分类代码
     */
    private String categoryCode;
    /**
     * MC 模板代码
     */
    private String templateCode;
    /**
     * 目标账号列表（1..500）
     */
    private List<String> accountIds;
    /**
     * 模板变量（键必须 ⊆ 模板 msg_config.params 且覆盖全部声明键）
     */
    private Map<String, Object> params;
    /**
     * 跳转链接（白名单前缀）
     */
    private String deepLink;
    /**
     * 业务跳转参数（键 ⊆ 模板 msg_config.params）
     */
    private Map<String, Object> bizParams;
    /**
     * 调用方业务键（幂等键1）
     */
    private String bizKey;
    /**
     * 可选推送
     */
    private Push push;

    /**
     * 可选推送配置。
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Push {

        /**
         * 是否触发推送
         */
        private Boolean enabled;
        /**
         * 推送模板代码（type=MP）
         */
        private String templateCode;

    }

}
