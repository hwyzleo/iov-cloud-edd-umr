package net.hwyz.iov.cloud.edd.umr.service.infrastructure.persistence.repository;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.pagehelper.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.MessageInboxItemDo;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.MessageRecordItemDo;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.MessageRecipientDo;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.MessageUnreadCount;
import net.hwyz.iov.cloud.edd.umr.service.domain.query.MessageRecordQuery;
import net.hwyz.iov.cloud.edd.umr.service.domain.repository.MessageRecipientRepository;
import net.hwyz.iov.cloud.edd.umr.service.infrastructure.persistence.mapper.MessageRecipientMapper;
import net.hwyz.iov.cloud.edd.umr.service.infrastructure.persistence.mapper.MessageWatermarkMapper;
import net.hwyz.iov.cloud.edd.umr.service.infrastructure.persistence.po.MessageInboxItemPo;
import net.hwyz.iov.cloud.edd.umr.service.infrastructure.persistence.po.MessageRecordItemPo;
import net.hwyz.iov.cloud.edd.umr.service.infrastructure.persistence.po.MessageRecipientPo;
import net.hwyz.iov.cloud.edd.umr.service.infrastructure.persistence.po.MessageUnreadCountPo;
import net.hwyz.iov.cloud.edd.umr.service.infrastructure.persistence.po.MessageWatermarkPo;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * 消息收件箱领域仓库实现。
 *
 * @author hwyz_leo
 */
@Slf4j
@Repository
@RequiredArgsConstructor
public class MessageRecipientRepositoryImpl implements MessageRecipientRepository {

    private static final TypeReference<Map<String, Object>> OBJECT_MAP = new TypeReference<>() {
    };

    private final MessageRecipientMapper messageRecipientMapper;
    private final MessageWatermarkMapper messageWatermarkMapper;
    private final ObjectMapper objectMapper;

    @Override
    public int insertIgnoreBatch(List<MessageRecipientDo> recipients) {
        if (recipients == null || recipients.isEmpty()) {
            return 0;
        }
        List<MessageRecipientPo> poList = new ArrayList<>(recipients.size());
        for (MessageRecipientDo recipient : recipients) {
            Date now = toDate(recipient.getCreateTime() == null ? Instant.now() : recipient.getCreateTime());
            poList.add(MessageRecipientPo.builder()
                    .messageId(recipient.getMessageId())
                    .accountId(recipient.getAccountId())
                    .pushRecordId(recipient.getPushRecordId())
                    .createTime(now)
                    .modifyTime(now)
                    .build());
        }
        return messageRecipientMapper.insertIgnoreBatch(poList);
    }

    @Override
    public boolean existsByMessageIdAndAccountId(Long messageId, String accountId) {
        return messageRecipientMapper.countByMessageIdAndAccountId(messageId, accountId) > 0;
    }

    @Override
    public List<MessageInboxItemDo> pageInbox(String accountId, String categoryCode, Instant cursorTime,
                                              Long cursorId, Instant now, int limit) {
        List<MessageInboxItemPo> poList = messageRecipientMapper.selectInboxPage(accountId, categoryCode,
                toDate(cursorTime), cursorId, toDate(now), limit);
        return toInboxList(poList);
    }

    @Override
    public Optional<MessageInboxItemDo> findInboxItemByMessageId(String accountId, Long messageId, Instant now) {
        return Optional.ofNullable(messageRecipientMapper.selectInboxByMessageId(accountId, messageId,
                toDate(now))).map(this::toInbox);
    }

    @Override
    public long countUnread(String accountId, String categoryCode, Instant now) {
        return messageRecipientMapper.countUnread(accountId, categoryCode, toDate(now));
    }

    @Override
    public List<MessageUnreadCount> countUnreadByCategory(String accountId, Instant now) {
        List<MessageUnreadCountPo> poList = messageRecipientMapper.countUnreadByCategory(accountId, toDate(now));
        List<MessageUnreadCount> result = new ArrayList<>(poList.size());
        for (MessageUnreadCountPo po : poList) {
            result.add(MessageUnreadCount.builder()
                    .code(po.getCode())
                    .count(po.getCount() == null ? 0L : po.getCount())
                    .build());
        }
        return result;
    }

    @Override
    public boolean markRead(String accountId, Long recipientId, Instant now) {
        return messageRecipientMapper.markRead(accountId, recipientId, toDate(now)) > 0;
    }

    @Override
    public int markAllRead(String accountId, String categoryCode, Instant now) {
        return messageRecipientMapper.markAllRead(accountId, categoryCode, toDate(now));
    }

    @Override
    public boolean logicalDelete(String accountId, Long recipientId, Instant now) {
        return messageRecipientMapper.logicalDelete(accountId, recipientId, toDate(now)) > 0;
    }

    @Override
    public boolean updatePushRecordId(Long recipientId, Long pushRecordId) {
        return messageRecipientMapper.updatePushRecordId(recipientId, pushRecordId) > 0;
    }

    @Override
    public Optional<Instant> getWatermark(String accountId) {
        MessageWatermarkPo po = messageWatermarkMapper.selectByAccount(accountId);
        if (po == null) {
            return Optional.empty();
        }
        Instant watermark = toInstant(po.getWatermark());
        return Optional.ofNullable(watermark);
    }

    @Override
    public boolean advanceWatermark(String accountId, Instant watermark, Instant now) {
        messageWatermarkMapper.insertIgnoreAccount(accountId, toDate(now));
        return messageWatermarkMapper.advanceWatermark(accountId, toDate(watermark), toDate(now)) > 0;
    }

    @Override
    public List<MessageRecordItemDo> pageRecord(MessageRecordQuery query) {
        List<MessageRecordItemPo> poList = messageRecipientMapper.selectPageRecord(query);
        List<MessageRecordItemDo> result = new ArrayList<>(poList.size());
        for (MessageRecordItemPo po : poList) {
            result.add(MessageRecordItemDo.builder()
                    .id(po.getId())
                    .messageId(po.getMessageId())
                    .accountId(po.getAccountId())
                    .categoryCode(po.getCategoryCode())
                    .categoryName(po.getCategoryName())
                    .title(po.getTitle())
                    .messageState(po.getMessageState())
                    .publishTime(toInstant(po.getPublishTime()))
                    .expireTime(toInstant(po.getExpireTime()))
                    .readTime(toInstant(po.getReadTime()))
                    .pushRecordId(po.getPushRecordId())
                    .createTime(toInstant(po.getCreateTime()))
                    .rowValid(po.getRowValid())
                    .build());
        }
        if (poList instanceof Page<?> page) {
            Page<MessageRecordItemDo> domainPage = new Page<>(page.getPageNum(), page.getPageSize(), page.isCount());
            domainPage.setTotal(page.getTotal());
            domainPage.addAll(result);
            return domainPage;
        }
        return result;
    }

    @Override
    public int deleteOrphan(int limit) {
        return messageRecipientMapper.deleteOrphan(limit);
    }

    @Override
    public long countOrphan() {
        return messageRecipientMapper.countOrphan();
    }

    private List<MessageInboxItemDo> toInboxList(List<MessageInboxItemPo> poList) {
        List<MessageInboxItemDo> result = new ArrayList<>(poList.size());
        for (MessageInboxItemPo po : poList) {
            result.add(toInbox(po));
        }
        return result;
    }

    private MessageInboxItemDo toInbox(MessageInboxItemPo po) {
        return MessageInboxItemDo.builder()
                .id(po.getRecipientId())
                .messageId(po.getMessageId())
                .categoryCode(po.getCategoryCode())
                .categoryName(po.getCategoryName())
                .title(po.getTitle())
                .content(po.getContent())
                .publishTime(toInstant(po.getPublishTime()))
                .readTime(toInstant(po.getReadTime()))
                .deepLink(po.getDeepLink())
                .bizParams(readJson(po.getBizParams()))
                .build();
    }

    private Map<String, Object> readJson(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return objectMapper.readValue(value, OBJECT_MAP);
        } catch (Exception e) {
            log.warn("消息 biz_params 解析失败 type={}", e.getClass().getSimpleName());
            return null;
        }
    }

    private static Date toDate(Instant instant) {
        return instant == null ? null : Date.from(instant);
    }

    private static Instant toInstant(Date date) {
        return date == null ? null : date.toInstant();
    }

}
