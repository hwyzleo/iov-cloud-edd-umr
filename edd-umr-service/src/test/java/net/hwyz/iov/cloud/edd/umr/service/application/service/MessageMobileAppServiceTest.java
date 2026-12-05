package net.hwyz.iov.cloud.edd.umr.service.application.service;

import net.hwyz.iov.cloud.edd.umr.service.BaseTest;
import net.hwyz.iov.cloud.edd.umr.service.application.dto.result.MessageInboxItemResult;
import net.hwyz.iov.cloud.edd.umr.service.application.dto.result.MessageInboxPageResult;
import net.hwyz.iov.cloud.edd.umr.service.application.dto.result.MessageCategoryResult;
import net.hwyz.iov.cloud.edd.umr.service.application.dto.result.MessageUnreadResult;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.MessageDo;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.MessageRecipientDo;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.MessageSource;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.MessageState;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.MessageTargetType;
import net.hwyz.iov.cloud.edd.umr.service.domain.repository.MessageRecipientRepository;
import net.hwyz.iov.cloud.edd.umr.service.domain.repository.MessageRepository;
import net.hwyz.iov.cloud.framework.common.exception.BusinessException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * APP 消息中心应用服务集成测试（游标分页、未读、已读、删除、公告物化）。
 *
 * @author hwyz_leo
 */
class MessageMobileAppServiceTest extends BaseTest {

    @Autowired
    private MessageMobileAppService messageMobileAppService;
    @Autowired
    private MessageRepository messageRepository;
    @Autowired
    private MessageRecipientRepository messageRecipientRepository;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    @DisplayName("TC-004-04：游标分页无重复无遗漏、分类过滤、账号隔离")
    void pageCursorAndIsolation() {
        Instant now = Instant.now().truncatedTo(ChronoUnit.MILLIS);
        String accountId = "acc-" + UUID.randomUUID();
        String otherAccount = "acc-" + UUID.randomUUID();
        Long first = publishedMessage("VEHICLE", now.minusSeconds(30), List.of(accountId));
        Long second = publishedMessage("SYSTEM", now.minusSeconds(20), List.of(accountId));
        Long third = publishedMessage("VEHICLE", now.minusSeconds(10), List.of(accountId));
        messageRecipientRepository.insertIgnoreBatch(List.of(
                recipient(first, accountId, now), recipient(second, accountId, now),
                recipient(third, accountId, now), recipient(first, otherAccount, now)));

        MessageInboxPageResult page1 = messageMobileAppService.page(accountId, null, 2, null);
        assertEquals(2, page1.getItems().size());
        assertEquals(third, page1.getItems().get(0).getMessageId());
        assertEquals(second, page1.getItems().get(1).getMessageId());
        assertNotNull(page1.getNextCursor());

        MessageInboxPageResult page2 = messageMobileAppService.page(accountId, page1.getNextCursor(), 2, null);
        assertEquals(1, page2.getItems().size());
        assertEquals(first, page2.getItems().get(0).getMessageId());
        assertNull(page2.getNextCursor());

        MessageInboxPageResult vehicle = messageMobileAppService.page(accountId, null, 10, "VEHICLE");
        assertEquals(2, vehicle.getItems().size());
        assertTrue(vehicle.getItems().stream().allMatch(item -> "VEHICLE".equals(item.getCategoryCode())));

        assertEquals(0, messageMobileAppService.page("acc-" + UUID.randomUUID(), null, 10, null)
                .getItems().size());
        assertEquals(1, messageMobileAppService.page(otherAccount, null, 10, null).getItems().size());
    }

    @Test
    @DisplayName("TC-004-05：未读数总数等于分类之和，已读幂等递减")
    void unreadAndRead() {
        Instant now = Instant.now().truncatedTo(ChronoUnit.MILLIS);
        String accountId = "acc-" + UUID.randomUUID();
        Long first = publishedMessage("VEHICLE", now.minusSeconds(30), List.of(accountId));
        Long second = publishedMessage("SYSTEM", now.minusSeconds(20), List.of(accountId));
        Long third = publishedMessage("VEHICLE", now.minusSeconds(10), List.of(accountId));
        messageRecipientRepository.insertIgnoreBatch(List.of(
                recipient(first, accountId, now), recipient(second, accountId, now),
                recipient(third, accountId, now)));

        MessageUnreadResult unread = messageMobileAppService.unreadCount(accountId);
        assertEquals(3, unread.getTotal());
        assertEquals(3, unread.getCategories().stream().mapToLong(item -> item.getCount()).sum());

        assertTrue(messageMobileAppService.read(accountId, first));
        MessageUnreadResult afterRead = messageMobileAppService.unreadCount(accountId);
        assertEquals(2, afterRead.getTotal());
        assertEquals(1, afterRead.getCategories().stream()
                .filter(item -> "VEHICLE".equals(item.getCode())).findFirst().orElseThrow().getCount());

        assertTrue(messageMobileAppService.read(accountId, first));
        assertEquals(2, messageMobileAppService.unreadCount(accountId).getTotal());

        assertEquals(2, messageMobileAppService.readAll(accountId, null));
        assertEquals(0, messageMobileAppService.unreadCount(accountId).getTotal());
    }

    @Test
    @DisplayName("TC-004-06：删除仅影响本账号收件箱；他人 id 返回记录不存在")
    void deleteIsolation() {
        Instant now = Instant.now().truncatedTo(ChronoUnit.MILLIS);
        String accountId = "acc-" + UUID.randomUUID();
        String otherAccount = "acc-" + UUID.randomUUID();
        Long messageId = publishedMessage("VEHICLE", now.minusSeconds(10), List.of(accountId, otherAccount));
        messageRecipientRepository.insertIgnoreBatch(List.of(
                recipient(messageId, accountId, now), recipient(messageId, otherAccount, now)));

        assertTrue(messageMobileAppService.delete(accountId, messageId));
        assertEquals(0, messageMobileAppService.page(accountId, null, 10, null).getItems().size());
        assertEquals(1, messageMobileAppService.page(otherAccount, null, 10, null).getItems().size());
        assertEquals(1, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM tb_message WHERE id = ?", Integer.class, messageId));

        Long foreignMessage = publishedMessage("VEHICLE", now.minusSeconds(5), List.of(otherAccount));
        messageRecipientRepository.insertIgnoreBatch(List.of(recipient(foreignMessage, otherAccount, now)));
        assertThrows(BusinessException.class, () -> messageMobileAppService.read(accountId, foreignMessage));
        assertThrows(BusinessException.class, () -> messageMobileAppService.delete(accountId, foreignMessage));
        assertThrows(BusinessException.class, () -> messageMobileAppService.detail(accountId, 999999999L));
    }

    @Test
    @DisplayName("详情返回正文、deepLink、bizParams 且不自动已读")
    void detail() {
        Instant now = Instant.now().truncatedTo(ChronoUnit.MILLIS);
        String accountId = "acc-" + UUID.randomUUID();
        MessageDo message = MessageDo.builder()
                .categoryCode("VEHICLE").title("标题").content("正文")
                .templateCode("MC_REMOTE_OPERATION_RESULT").source(MessageSource.API)
                .targetType(MessageTargetType.LIST).targetAccountIds(List.of(accountId))
                .deepLink("iovapp://message/detail")
                .bizParams(Map.of("operationName", "远程锁车"))
                .messageState(MessageState.PUBLISHED).publishTime(now.minusSeconds(5))
                .expireTime(now.plusSeconds(86400)).pushEnabled(false)
                .rowVersion(1).rowValid(true).createTime(now).modifyTime(now)
                .build();
        Long messageId = messageRepository.insert(message);
        messageRecipientRepository.insertIgnoreBatch(List.of(recipient(messageId, accountId, now)));

        MessageInboxItemResult item = messageMobileAppService.detail(accountId, messageId);
        assertEquals("正文", item.getContent());
        assertEquals("iovapp://message/detail", item.getDeepLink());
        assertEquals("远程锁车", item.getBizParams().get("operationName"));
        assertFalse(item.isRead());
        assertFalse(messageMobileAppService.detail(accountId, messageId).isRead());
    }

    @Test
    @DisplayName("TC-004-07：全员公告首次拉取物化、二次不重复、撤回后不可见")
    void announcementMaterialize() {
        Instant now = Instant.now().truncatedTo(ChronoUnit.MILLIS);
        String accountId = "acc-" + UUID.randomUUID();
        MessageDo announcement = MessageDo.builder()
                .categoryCode("ANNOUNCEMENT").title("公告").content("公告正文")
                .templateCode("MC_REMOTE_OPERATION_RESULT").source(MessageSource.MPT)
                .targetType(MessageTargetType.ALL)
                .messageState(MessageState.PUBLISHED).publishTime(now.minusSeconds(5))
                .expireTime(now.plusSeconds(86400)).pushEnabled(false)
                .rowVersion(1).rowValid(true).createTime(now).modifyTime(now)
                .build();
        Long messageId = messageRepository.insert(announcement);

        MessageInboxPageResult first = messageMobileAppService.page(accountId, null, 20, null);
        assertTrue(first.getItems().stream().anyMatch(item -> messageId.equals(item.getMessageId())));
        assertEquals(1, recipientCount(messageId, accountId));

        messageMobileAppService.page(accountId, null, 20, null);
        assertEquals(1, recipientCount(messageId, accountId));

        assertTrue(messageRepository.revoke(messageId, 1, now, "tester"));
        assertEquals(0, messageMobileAppService.page(accountId, null, 20, null).getItems().stream()
                .filter(item -> messageId.equals(item.getMessageId())).count());
    }

    @Test
    @DisplayName("分类列表返回有效分类与未读数")
    void categories() {
        String accountId = "acc-" + UUID.randomUUID();
        List<MessageCategoryResult> categories = messageMobileAppService.categories(accountId);
        assertTrue(categories.stream().anyMatch(item -> "VEHICLE".equals(item.getCode())));
        assertTrue(categories.stream().anyMatch(item -> "SYSTEM".equals(item.getCode())));
        assertTrue(categories.stream().anyMatch(item -> "ANNOUNCEMENT".equals(item.getCode())));
        assertTrue(categories.stream().allMatch(item -> item.getUnreadCount() != null));
    }

    private Long publishedMessage(String category, Instant publishTime, List<String> accounts) {
        Instant now = Instant.now().truncatedTo(ChronoUnit.MILLIS);
        MessageDo message = MessageDo.builder()
                .categoryCode(category).title("标题" + publishTime.toEpochMilli()).content("正文")
                .templateCode("MC_REMOTE_OPERATION_RESULT").source(MessageSource.API)
                .targetType(MessageTargetType.LIST)
                .targetAccountIds(new ArrayList<>(accounts))
                .messageState(MessageState.PUBLISHED).publishTime(publishTime)
                .expireTime(now.plusSeconds(86400)).pushEnabled(false)
                .rowVersion(1).rowValid(true).createTime(now).modifyTime(now)
                .build();
        return messageRepository.insert(message);
    }

    private MessageRecipientDo recipient(Long messageId, String accountId, Instant now) {
        return MessageRecipientDo.builder()
                .messageId(messageId).accountId(accountId)
                .rowVersion(1).rowValid(true).createTime(now).modifyTime(now)
                .build();
    }

    private Integer recipientCount(Long messageId, String accountId) {
        return jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM tb_message_recipient WHERE message_id = ? AND account_id = ?",
                Integer.class, messageId, accountId);
    }

}
