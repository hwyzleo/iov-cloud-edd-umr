package net.hwyz.iov.cloud.edd.umr.service.infrastructure.scheduler;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.edd.umr.service.domain.repository.PushRecordRepository;
import net.hwyz.iov.cloud.edd.umr.service.infrastructure.config.PushRecordProperties;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

/**
 * 投递记录保留期清理：每日 03:00 扫描到期记录并物理删除。
 * <p>
 * 单批失败记录告警并留待下一周期；不记录 VIN、token 或 extras 值。
 *
 * @author hwyz_leo
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PushRecordCleanupScheduler {

    private final PushRecordRepository pushRecordRepository;
    private final PushRecordProperties properties;
    private final Clock clock;

    /**
     * 定时清理。
     */
    @Scheduled(cron = "${umr.push-record.cleanup.cron:0 0 3 * * ?}", zone = "UTC")
    public void cleanup() {
        if (!properties.isEnabled() || !properties.getCleanup().isEnabled()) {
            return;
        }
        Instant now = clock.instant();
        long started = System.currentTimeMillis();
        long deleted = 0;
        int batches = 0;
        int maxBatches = properties.getCleanup().getMaxBatchesPerRun();
        int batchSize = properties.getCleanup().getBatchSize();
        try {
            if (properties.getCleanup().isDryRun()) {
                long remaining = pushRecordRepository.countExpired(now);
                log.info("投递记录清理 dry-run expired={} cost_ms={}", remaining,
                        System.currentTimeMillis() - started);
                return;
            }
            while (batches < maxBatches) {
                List<Long> ids = pushRecordRepository.findExpiredIds(now, batchSize);
                if (ids.isEmpty()) {
                    break;
                }
                int rows = pushRecordRepository.deleteByIds(ids);
                deleted += rows;
                batches++;
                log.info("投递记录清理批次 batch={} deleted={} cost_ms={}", batches, rows,
                        System.currentTimeMillis() - started);
            }
            long remaining = pushRecordRepository.countExpired(now);
            log.info("投递记录清理完成 deleted={} remaining={} batches={} cost_ms={}",
                    deleted, remaining, batches, System.currentTimeMillis() - started);
        } catch (Exception e) {
            log.error("投递记录清理失败 deleted={} batches={} type={}",
                    deleted, batches, e.getClass().getSimpleName(), e);
        }
    }

}
