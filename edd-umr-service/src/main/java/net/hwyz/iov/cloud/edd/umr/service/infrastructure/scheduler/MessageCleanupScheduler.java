package net.hwyz.iov.cloud.edd.umr.service.infrastructure.scheduler;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.edd.umr.service.domain.repository.MessageRecipientRepository;
import net.hwyz.iov.cloud.edd.umr.service.domain.repository.MessageRepository;
import net.hwyz.iov.cloud.edd.umr.service.infrastructure.config.MessageProperties;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * 消息中心有效期清理：每日 03:30 UTC 先删过期主体，再删孤儿收件箱记录。
 * <p>
 * 宽限 7 天便于排障；单批失败仅告警并留待下一周期；日志不记录账号与正文。
 *
 * @author hwyz_leo
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MessageCleanupScheduler {

    private final MessageRepository messageRepository;
    private final MessageRecipientRepository messageRecipientRepository;
    private final MessageProperties properties;
    private final Clock clock;

    /**
     * 定时清理。
     */
    @Scheduled(cron = "${umr.message.cleanup.cron:0 30 3 * * ?}", zone = "UTC")
    public void cleanup() {
        if (!properties.isEnabled() || !properties.getCleanup().isEnabled()) {
            return;
        }
        Instant now = clock.instant();
        Instant cutoff = now.minus(Math.max(properties.getCleanup().getGraceDays(), 0), ChronoUnit.DAYS);
        long started = System.currentTimeMillis();
        int batchSize = properties.getCleanup().getBatchSize();
        int maxBatches = properties.getCleanup().getMaxBatchesPerRun();
        try {
            if (properties.getCleanup().isDryRun()) {
                long expired = messageRepository.countExpired(cutoff);
                long orphans = messageRecipientRepository.countOrphan();
                log.info("消息中心清理 dry-run expired={} orphans={} cost_ms={}",
                        expired, orphans, System.currentTimeMillis() - started);
                return;
            }
            long deletedMessages = 0;
            int messageBatches = 0;
            while (messageBatches < maxBatches) {
                List<Long> ids = messageRepository.findExpiredIds(cutoff, batchSize);
                if (ids.isEmpty()) {
                    break;
                }
                deletedMessages += messageRepository.deleteByIds(ids);
                messageBatches++;
            }
            long deletedRecipients = 0;
            int recipientBatches = 0;
            while (recipientBatches < maxBatches) {
                int rows = messageRecipientRepository.deleteOrphan(batchSize);
                if (rows <= 0) {
                    break;
                }
                deletedRecipients += rows;
                recipientBatches++;
            }
            log.info("消息中心清理完成 deletedMessages={} deletedRecipients={} batches={} cost_ms={}",
                    deletedMessages, deletedRecipients, messageBatches + recipientBatches,
                    System.currentTimeMillis() - started);
        } catch (Exception e) {
            log.error("消息中心清理失败 type={}", e.getClass().getSimpleName(), e);
        }
    }

}
