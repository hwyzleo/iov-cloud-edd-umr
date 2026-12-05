package net.hwyz.iov.cloud.edd.umr.service.infrastructure.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 消息中心配置（开关、有效期、deepLink 白名单、发送上限、清理与 APP 鉴权头）。
 *
 * @author hwyz_leo
 */
@Data
@Component("messageProperties")
@ConfigurationProperties(prefix = "umr.message")
public class MessageProperties {

    /**
     * 总开关：false 时关闭消息中心入口与清理调度
     */
    private boolean enabled = true;

    /**
     * 默认有效期天数
     */
    private int defaultTtlDays = 180;

    /**
     * 有效期上限天数
     */
    private int maxTtlDays = 365;

    /**
     * deepLink 白名单
     */
    private Deeplink deeplink = new Deeplink();

    /**
     * 内部契约发送限制
     */
    private Send send = new Send();

    /**
     * 全员公告物化限制
     */
    private Materialize materialize = new Materialize();

    /**
     * 清理配置
     */
    private Cleanup cleanup = new Cleanup();

    /**
     * APP 接口配置
     */
    private Mobile mobile = new Mobile();

    @Data
    public static class Deeplink {
        /** 允许的 scheme 前缀（默认 https 与 iovapp://） **/
        private List<String> allowedSchemes = List.of("https", "iovapp://");
    }

    @Data
    public static class Send {
        /** 单次 accountIds 上限 **/
        private int maxAccountIds = 500;
    }

    @Data
    public static class Materialize {
        /** 单次物化上限（风险 R-01） **/
        private int maxPerCall = 100;
    }

    @Data
    public static class Cleanup {
        /** 是否启用清理 **/
        private boolean enabled = true;
        /** 每日清理 cron **/
        private String cron = "0 30 3 * * ?";
        /** 单批删除行数 **/
        private int batchSize = 500;
        /** 单次最多批数 **/
        private int maxBatchesPerRun = 20;
        /** 仅计数不删除 **/
        private boolean dryRun = false;
        /** 过期宽限天数 **/
        private int graceDays = 7;
    }

    @Data
    public static class Mobile {
        /** SGW 透传账号头 **/
        private String authHeader = "X-Account-Id";
        /** 列表默认页大小 **/
        private int defaultPageSize = 20;
        /** 列表页大小上限 **/
        private int maxPageSize = 50;
    }

}
