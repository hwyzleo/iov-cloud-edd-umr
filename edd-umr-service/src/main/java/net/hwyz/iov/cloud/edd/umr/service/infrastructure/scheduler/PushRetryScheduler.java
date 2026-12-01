package net.hwyz.iov.cloud.edd.umr.service.infrastructure.scheduler;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.edd.umr.service.application.service.PushAppService;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.PushRecordDo;
import net.hwyz.iov.cloud.edd.umr.service.domain.repository.PushRecordRepository;
import net.hwyz.iov.cloud.edd.umr.service.infrastructure.config.PushRecordProperties;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

/**
 * 投递重试调度：扫描到期 PENDING 记录，CAS 抢占后重新投递。
 * <p>
 * 多实例为至少一次语义；CAS 降低并发重复，不承诺全局恰好一次。
 *
 * @author hwyz_leo
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PushRetryScheduler {

    private final PushRecordRepository pushRecordRepository;
    private final PushAppService pushAppService;
    private final PushRecordProperties properties;
    private final Clock clock;

    /**
     * 定时扫描并重试。
     */
    @Scheduled(fixedDelayString = "#{@pushRecordProperties.retry.scanInterval.toMillis()}")
    public void scan() {
        if (!properties.isEnabled()) {
            return;
        }
        Instant now = clock.instant();
        int batchSize = properties.getRetry().getBatchSize();
        List<PushRecordDo> due;
        try {
            due = pushRecordRepository.findDueRetries(now, batchSize);
        } catch (Exception e) {
            log.error("重试扫描失败 type={}", e.getClass().getSimpleName(), e);
            return;
        }
        for (PushRecordDo record : due) {
            try {
                if (!pushRecordRepository.claimRetry(record.getId(), record.getRowVersion(), now)) {
                    continue;
                }
                PushRecordDo claimed = pushRecordRepository.getById(record.getId()).orElse(null);
                if (claimed == null) {
                    continue;
                }
                pushAppService.retry(claimed);
            } catch (Exception e) {
                log.error("投递重试异常 id={} type={}", record.getId(), e.getClass().getSimpleName(), e);
            }
        }
    }

}
