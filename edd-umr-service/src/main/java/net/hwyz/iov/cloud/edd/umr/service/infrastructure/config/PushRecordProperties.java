package net.hwyz.iov.cloud.edd.umr.service.infrastructure.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * 投递记录、重试、保留期与受控 extras 配置。
 *
 * @author hwyz_leo
 */
@Data
@Component("pushRecordProperties")
@ConfigurationProperties(prefix = "umr.push-record")
public class PushRecordProperties {

    /**
     * 总开关：false 时关闭投递记录、重试与清理
     */
    private boolean enabled = true;

    /**
     * 重试配置
     */
    private Retry retry = new Retry();

    /**
     * 保留期配置
     */
    private Retention retention = new Retention();

    /**
     * 清理配置
     */
    private Cleanup cleanup = new Cleanup();

    /**
     * 受控 extras 配置
     */
    private Extras extras = new Extras();

    /**
     * VIN HMAC 密钥（由配置中心注入，禁止入库/落日志）
     */
    private String vinHmacKey;

    @Data
    public static class Retry {
        /** 扫描间隔 **/
        private Duration scanInterval = Duration.ofSeconds(30);
        /** 单批扫描条数 **/
        private int batchSize = 50;
        /** 重试次数上限（不含首次） **/
        private int maxAttempts = 3;
        /** 第 n 次重试退避间隔 **/
        private List<Duration> backoff = new ArrayList<>(List.of(
                Duration.ofSeconds(30), Duration.ofMinutes(2), Duration.ofMinutes(10)));
    }

    @Data
    public static class Retention {
        /** 默认保留天数 **/
        private int defaultDays = 90;
        /** 记录级覆盖硬上限 **/
        private int maxDays = 180;
    }

    @Data
    public static class Cleanup {
        /** 是否启用清理 **/
        private boolean enabled = true;
        /** 每日清理 cron **/
        private String cron = "0 0 3 * * ?";
        /** 单批删除行数 **/
        private int batchSize = 500;
        /** 单次最多批数 **/
        private int maxBatchesPerRun = 20;
        /** 仅计数不删除 **/
        private boolean dryRun = false;
    }

    @Data
    public static class Extras {
        /** 受控 extras 总开关 **/
        private boolean enabled = true;
    }

}
