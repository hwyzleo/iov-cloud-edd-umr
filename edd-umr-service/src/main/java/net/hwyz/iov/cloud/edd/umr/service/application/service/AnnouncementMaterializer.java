package net.hwyz.iov.cloud.edd.umr.service.application.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.MessageRecipientDo;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.AnnouncementCandidate;
import net.hwyz.iov.cloud.edd.umr.service.domain.repository.MessageRecipientRepository;
import net.hwyz.iov.cloud.edd.umr.service.domain.repository.MessageRepository;
import net.hwyz.iov.cloud.edd.umr.service.infrastructure.config.MessageProperties;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

/**
 * 全员公告按需物化：账号首次拉取时以 (message_id, account_id) 唯一键幂等物化并推进水位。
 *
 * @author hwyz_leo
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AnnouncementMaterializer {

    private final MessageRepository messageRepository;
    private final MessageRecipientRepository messageRecipientRepository;
    private final MessageProperties messageProperties;
    private final Clock clock;

    /**
     * 物化账号可见的全员公告（单次上限 max-per-call）。
     *
     * @param accountId 账号
     */
    public void materialize(String accountId) {
        if (accountId == null || accountId.isBlank()) {
            return;
        }
        Instant now = clock.instant();
        Instant watermark = messageRecipientRepository.getWatermark(accountId).orElse(Instant.EPOCH);
        int limit = Math.max(messageProperties.getMaterialize().getMaxPerCall(), 1);
        List<AnnouncementCandidate> candidates = messageRepository.findAnnouncements(watermark, now, limit);
        if (candidates.isEmpty()) {
            return;
        }
        List<MessageRecipientDo> recipients = new ArrayList<>(candidates.size());
        Instant maxPublishTime = null;
        for (AnnouncementCandidate candidate : candidates) {
            recipients.add(MessageRecipientDo.builder()
                    .messageId(candidate.getMessageId())
                    .accountId(accountId)
                    .rowVersion(1)
                    .rowValid(true)
                    .createTime(now)
                    .modifyTime(now)
                    .build());
            if (maxPublishTime == null || candidate.getPublishTime().isAfter(maxPublishTime)) {
                maxPublishTime = candidate.getPublishTime();
            }
        }
        int inserted = messageRecipientRepository.insertIgnoreBatch(recipients);
        Instant nextWatermark = maxPublishTime;
        if (candidates.size() >= limit && nextWatermark != null) {
            // 批次被截断：水位回退 1ms，保证同一 publish_time 的公告不被跳过（唯一键保证幂等）
            nextWatermark = nextWatermark.minus(1, ChronoUnit.MILLIS);
        }
        messageRecipientRepository.advanceWatermark(accountId, nextWatermark, now);
        log.info("全员公告物化完成 candidates={} inserted={}", candidates.size(), inserted);
    }

}
