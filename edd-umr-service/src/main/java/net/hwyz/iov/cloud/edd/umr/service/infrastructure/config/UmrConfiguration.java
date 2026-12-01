package net.hwyz.iov.cloud.edd.umr.service.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.time.Clock;

/**
 * UMR 基础配置：UTC 时钟与定时任务开关。
 *
 * @author hwyz_leo
 */
@Configuration
@EnableScheduling
public class UmrConfiguration {

    /**
     * UTC 时钟（时间列统一 UTC，测试可替换为固定时钟）。
     *
     * @return UTC 时钟
     */
    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }

}
