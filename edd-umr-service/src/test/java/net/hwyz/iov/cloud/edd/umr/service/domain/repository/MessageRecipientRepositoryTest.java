package net.hwyz.iov.cloud.edd.umr.service.domain.repository;

import net.hwyz.iov.cloud.edd.umr.service.BaseTest;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.MessageDo;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.MessageInboxItemDo;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.MessageRecipientDo;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.MessageSource;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.MessageState;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.MessageTargetType;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.MessageUnreadCount;
import net.hwyz.iov.cloud.edd.umr.service.domain.query.MessageRecordQuery;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 消息收件箱仓库集成测试（事务回滚）。
 *
 * @author hwyz_leo
 */
class MessageRecipientRepositoryTest extends BaseTest {

    @Autowired
    private MessageRepository messageRepository;
    @Autowired
    private MessageRecipientRepository messageRecipientRepository;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    @DisplayName("批量插入幂等：同 (message_id, account_id) 仅一条")
    void insertIgnoreIdempotent() {
        Instant now = Instant.now().truncatedTo(ChronoUnit.MILLIS);
        Long messageId = insertPublishedMessage(now.minusSeconds(10), now.plusSeconds(86400), "VEHICLE");
        String accountId = "acc-" + UUID.randomUUID();

        assertEquals(1, messageRecipientRepository.insertIgnoreBatch(List.of(recipient(messageId, accountId, now))));
        assertEquals(0, messageRecipientRepository.insertIgnoreBatch(List.of(recipient(messageId, accountId, now))));
        assertTrue(messageRecipientRepository.existsByMessageIdAndAccountId(messageId, accountId));
    }

    @Test
    @DisplayName("游标分页：publishTime 倒序、无重复无遗漏、分类过滤")
    void pageInbox() {
        Instant now = Instant.now().truncatedTo(ChronoUnit.MILLIS);
        String accountId = "acc-" + UUID.randomUUID();
        String otherAccount = "acc-" + UUID.randomUUID();
        Long first = insertPublishedMessage(now.minusSeconds(30), now.plusSeconds(86400), "VEHICLE");
        Long second = insertPublishedMessage(now.minusSeconds(20), now.plusSeconds(86400), "SYSTEM");
        Long third = insertPublishedMessage(now.minusSeconds(10), now.plusSeconds(86400), "VEHICLE");
        Long hidden = insertDraftMessage(now.plusSeconds(60), now.plusSeconds(86400));
        Long expired = insertPublishedMessage(now.minusSeconds(5), now.minusSeconds(1), "SYSTEM");
        messageRecipientRepository.insertIgnoreBatch(List.of(
                recipient(first, accountId, now), recipient(second, accountId, now),
                recipient(third, accountId, now), recipient(hidden, accountId, now),
                recipient(expired, accountId, now), recipient(first, otherAccount, now)));

        List<MessageInboxItemDo> page1 = messageRecipientRepository.pageInbox(accountId, null, null, null, now, 2);
        assertEquals(2, page1.size());
        assertEquals(third, page1.get(0).getMessageId());
        assertEquals(second, page1.get(1).getMessageId());

        MessageInboxItemDo last = page1.get(1);
        List<MessageInboxItemDo> page2 = messageRecipientRepository.pageInbox(accountId, null,
                last.getPublishTime(), last.getMessageId(), now, 2);
        assertEquals(1, page2.size());
        assertEquals(first, page2.get(0).getMessageId());

        List<MessageInboxItemDo> vehicle = messageRecipientRepository.pageInbox(accountId, "VEHICLE",
                null, null, now, 10);
        assertEquals(2, vehicle.size());
        assertTrue(vehicle.stream().allMatch(item -> "VEHICLE".equals(item.getCategoryCode())));
        assertTrue(messageRecipientRepository.pageInbox(otherAccount, null, null, null, now, 10).size() == 1);
    }

    @Test
    @DisplayName("未读数、已读幂等、全部已读与逻辑删除")
    void unreadAndReadState() {
        Instant now = Instant.now().truncatedTo(ChronoUnit.MILLIS);
        String accountId = "acc-" + UUID.randomUUID();
        Long first = insertPublishedMessage(now.minusSeconds(30), now.plusSeconds(86400), "VEHICLE");
        Long second = insertPublishedMessage(now.minusSeconds(20), now.plusSeconds(86400), "SYSTEM");
        Long third = insertPublishedMessage(now.minusSeconds(10), now.plusSeconds(86400), "VEHICLE");
        messageRecipientRepository.insertIgnoreBatch(List.of(
                recipient(first, accountId, now), recipient(second, accountId, now),
                recipient(third, accountId, now)));

        assertEquals(3, messageRecipientRepository.countUnread(accountId, null, now));
        assertEquals(2, messageRecipientRepository.countUnread(accountId, "VEHICLE", now));
        List<MessageUnreadCount> byCategory = messageRecipientRepository.countUnreadByCategory(accountId, now);
        assertEquals(2, byCategory.stream().filter(item -> "VEHICLE".equals(item.getCode()))
                .findFirst().orElseThrow().getCount());

        Long recipientId = messageRecipientRepository.findInboxItemByMessageId(accountId, first, now)
                .orElseThrow().getId();
        assertTrue(messageRecipientRepository.markRead(accountId, recipientId, now));
        assertFalse(messageRecipientRepository.markRead(accountId, recipientId, now));
        assertEquals(2, messageRecipientRepository.countUnread(accountId, null, now));
        assertEquals(1, messageRecipientRepository.countUnread(accountId, "VEHICLE", now));

        assertEquals(1, messageRecipientRepository.markAllRead(accountId, "VEHICLE", now));
        assertEquals(1, messageRecipientRepository.countUnread(accountId, null, now));

        assertTrue(messageRecipientRepository.logicalDelete(accountId, recipientId,
                Instant.now().truncatedTo(ChronoUnit.MILLIS)));
        assertEquals(1, messageRecipientRepository.countUnread(accountId, null, now));
        assertTrue(messageRecipientRepository.pageInbox(accountId, null, null, null, now, 10).stream()
                .noneMatch(item -> first.equals(item.getMessageId())));
    }

    @Test
    @DisplayName("水位仅前进、投递记录回填与发送记录过滤")
    void watermarkPushRecordAndRecordPage() {
        Instant now = Instant.now().truncatedTo(ChronoUnit.MILLIS);
        String accountId = "acc-" + UUID.randomUUID();
        Long messageId = insertPublishedMessage(now.minusSeconds(10), now.plusSeconds(86400), "VEHICLE");
        messageRecipientRepository.insertIgnoreBatch(List.of(recipient(messageId, accountId, now)));

        assertTrue(messageRecipientRepository.getWatermark(accountId).isEmpty());
        assertTrue(messageRecipientRepository.advanceWatermark(accountId, now.minusSeconds(20), now));
        assertEquals(now.minusSeconds(20), messageRecipientRepository.getWatermark(accountId).orElseThrow());
        assertTrue(messageRecipientRepository.advanceWatermark(accountId, now.minusSeconds(30), now));
        assertEquals(now.minusSeconds(20), messageRecipientRepository.getWatermark(accountId).orElseThrow());
        assertTrue(messageRecipientRepository.advanceWatermark(accountId, now, now));
        assertEquals(now, messageRecipientRepository.getWatermark(accountId).orElseThrow());

        Long recipientId = messageRecipientRepository.findInboxItemByMessageId(accountId, messageId, now)
                .orElseThrow().getId();
        assertTrue(messageRecipientRepository.updatePushRecordId(recipientId, 987654L));
        assertEquals(987654L, jdbcTemplate.queryForObject(
                "SELECT push_record_id FROM tb_message_recipient WHERE id = ?", Long.class, recipientId));

        List<?> records = messageRecipientRepository.pageRecord(MessageRecordQuery.builder()
                .messageId(messageId).accountId(accountId).rowValid(1).build());
        assertEquals(1, records.size());
        assertEquals(0, messageRecipientRepository.pageRecord(MessageRecordQuery.builder()
                .messageId(messageId).readState("READ").rowValid(1).build()).size());
        assertEquals(1, messageRecipientRepository.pageRecord(MessageRecordQuery.builder()
                .messageId(messageId).readState("UNREAD").rowValid(1).build()).size());
        assertTrue(messageRecipientRepository.markRead(accountId, recipientId, now));
        assertEquals(1, messageRecipientRepository.pageRecord(MessageRecordQuery.builder()
                .messageId(messageId).readState("READ").rowValid(1).build()).size());
    }

    private Long insertPublishedMessage(Instant publishTime, Instant expireTime, String category) {
        Instant now = Instant.now().truncatedTo(ChronoUnit.MILLIS);
        MessageDo message = MessageDo.builder()
                .categoryCode(category)
                .title("标题")
                .content("正文")
                .templateCode("MC_REMOTE_OPERATION_RESULT")
                .source(MessageSource.API)
                .targetType(MessageTargetType.LIST)
                .targetAccountIds(new ArrayList<>(List.of("1000001")))
                .messageState(MessageState.PUBLISHED)
                .publishTime(publishTime)
                .expireTime(expireTime)
                .pushEnabled(false)
                .rowVersion(1)
                .rowValid(true)
                .createTime(now)
                .modifyTime(now)
                .build();
        return messageRepository.insert(message);
    }

    private Long insertDraftMessage(Instant publishTime, Instant expireTime) {
        Instant now = Instant.now().truncatedTo(ChronoUnit.MILLIS);
        MessageDo message = MessageDo.builder()
                .categoryCode("VEHICLE")
                .title("草稿")
                .content("草稿正文")
                .templateCode("MC_REMOTE_OPERATION_RESULT")
                .source(MessageSource.MPT)
                .targetType(MessageTargetType.LIST)
                .targetAccountIds(new ArrayList<>(List.of("1000001")))
                .messageState(MessageState.DRAFT)
                .publishTime(publishTime)
                .expireTime(expireTime)
                .pushEnabled(false)
                .rowVersion(1)
                .rowValid(true)
                .createTime(now)
                .modifyTime(now)
                .build();
        return messageRepository.insert(message);
    }

    private MessageRecipientDo recipient(Long messageId, String accountId, Instant now) {
        return MessageRecipientDo.builder()
                .messageId(messageId)
                .accountId(accountId)
                .rowVersion(1)
                .rowValid(true)
                .createTime(now)
                .modifyTime(now)
                .build();
    }

}
