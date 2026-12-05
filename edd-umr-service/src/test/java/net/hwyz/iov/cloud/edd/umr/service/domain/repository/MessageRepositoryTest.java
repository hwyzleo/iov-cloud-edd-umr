package net.hwyz.iov.cloud.edd.umr.service.domain.repository;

import net.hwyz.iov.cloud.edd.umr.service.BaseTest;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.MessageDo;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.AnnouncementCandidate;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.MessageSource;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.MessageState;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.MessageTargetType;
import net.hwyz.iov.cloud.edd.umr.service.domain.query.MessageQuery;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 消息主体仓库集成测试（事务回滚）。
 *
 * @author hwyz_leo
 */
class MessageRepositoryTest extends BaseTest {

    @Autowired
    private MessageRepository messageRepository;

    @Test
    @DisplayName("新增/查询：JSON 账号列表与业务参数往返")
    void insertAndLoad() {
        Instant now = Instant.now().truncatedTo(ChronoUnit.MILLIS);
        MessageDo message = message(MessageState.PUBLISHED, now.minusSeconds(60), now.plusSeconds(86400),
                List.of("1000001", "1000002"));
        message.setBizParams(Map.of("operationName", "远程锁车"));
        Long id = messageRepository.insert(message);
        assertNotNull(id);

        MessageDo loaded = messageRepository.getById(id).orElseThrow();
        assertEquals(List.of("1000001", "1000002"), loaded.getTargetAccountIds());
        assertEquals("远程锁车", loaded.getBizParams().get("operationName"));
        assertEquals(MessageState.PUBLISHED, loaded.getMessageState());
        assertEquals(MessageSource.API, loaded.getSource());
        assertEquals("正文", loaded.getContent());
    }

    @Test
    @DisplayName("状态机：DRAFT → PUBLISHED → REVOKED，CAS 拒绝重复迁移")
    void stateMachine() {
        Instant now = Instant.now().truncatedTo(ChronoUnit.MILLIS);
        MessageDo message = message(MessageState.DRAFT, null, now.plusSeconds(86400), null);
        Long id = messageRepository.insert(message);

        assertTrue(messageRepository.publish(id, 1, now, now.plusSeconds(86400), "tester"));
        MessageDo published = messageRepository.getById(id).orElseThrow();
        assertEquals(MessageState.PUBLISHED, published.getMessageState());
        assertEquals(now, published.getPublishTime());
        assertFalse(messageRepository.publish(id, 1, now, now.plusSeconds(86400), "tester"));

        assertTrue(messageRepository.revoke(id, published.getRowVersion(), now, "tester"));
        assertEquals(MessageState.REVOKED, messageRepository.getById(id).orElseThrow().getMessageState());
        assertFalse(messageRepository.revoke(id, published.getRowVersion(), now, "tester"));
    }

    @Test
    @DisplayName("草稿乐观锁更新：仅 DRAFT 且版本匹配")
    void updateDraft() {
        Instant now = Instant.now().truncatedTo(ChronoUnit.MILLIS);
        MessageDo message = message(MessageState.DRAFT, null, now.plusSeconds(86400), null);
        Long id = messageRepository.insert(message);

        MessageDo draft = messageRepository.getById(id).orElseThrow();
        draft.setTitle("新标题");
        draft.setRowVersion(1);
        assertTrue(messageRepository.updateDraft(draft));

        MessageDo loaded = messageRepository.getById(id).orElseThrow();
        assertEquals("新标题", loaded.getTitle());
        assertEquals(2, loaded.getRowVersion());
        assertFalse(messageRepository.updateDraft(draft));
    }

    @Test
    @DisplayName("业务幂等键查询与分类引用统计")
    void bizKeyAndReference() {
        Instant now = Instant.now().truncatedTo(ChronoUnit.MILLIS);
        String bizKey = "TC-" + UUID.randomUUID();
        String category = "TC" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        MessageDo message = message(MessageState.PUBLISHED, now, now.plusSeconds(86400), List.of("1000001"));
        message.setBizKey(bizKey);
        message.setCategoryCode(category);
        Long id = messageRepository.insert(message);

        assertEquals(id, messageRepository.getByBizKey(bizKey, message.getTemplateCode()).orElseThrow().getId());
        assertTrue(messageRepository.existsActiveByCategoryCode(category));
        assertEquals(1, messageRepository.deleteByIds(List.of(id)));
        assertFalse(messageRepository.existsActiveByCategoryCode(category));
    }

    @Test
    @DisplayName("全员公告候选按水位前进，到期消息可清理")
    void announcementsAndExpire() {
        Instant now = Instant.now().truncatedTo(ChronoUnit.MILLIS);
        MessageDo first = message(MessageState.PUBLISHED, now.minusSeconds(20), now.plusSeconds(86400), null);
        first.setTargetType(MessageTargetType.ALL);
        messageRepository.insert(first);
        MessageDo second = message(MessageState.PUBLISHED, now.minusSeconds(10), now.plusSeconds(86400), null);
        second.setTargetType(MessageTargetType.ALL);
        messageRepository.insert(second);

        List<AnnouncementCandidate> all = messageRepository.findAnnouncements(Instant.EPOCH, now, 100);
        assertTrue(all.size() >= 2);
        assertTrue(all.stream().anyMatch(item -> item.getMessageId().equals(first.getId())));
        List<AnnouncementCandidate> afterWatermark = messageRepository.findAnnouncements(
                first.getPublishTime(), now, 100);
        assertTrue(afterWatermark.stream().noneMatch(item -> item.getMessageId().equals(first.getId())));

        MessageDo expired = message(MessageState.PUBLISHED, now.minusSeconds(60), now.minusSeconds(10), null);
        Long expiredId = messageRepository.insert(expired);
        assertTrue(messageRepository.findExpiredIds(now, 100).contains(expiredId));
        assertTrue(messageRepository.countExpired(now) >= 1);
        assertEquals(1, messageRepository.deleteByIds(List.of(expiredId)));
        assertTrue(messageRepository.getById(expiredId).isEmpty());
    }

    @Test
    @DisplayName("分页查询按状态与分类过滤")
    void pageFilter() {
        Instant now = Instant.now().truncatedTo(ChronoUnit.MILLIS);
        String category = "TC" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        MessageDo draft = message(MessageState.DRAFT, null, now.plusSeconds(86400), null);
        draft.setCategoryCode(category);
        draft.setTitle("分页命中标题");
        messageRepository.insert(draft);

        List<MessageDo> list = messageRepository.page(MessageQuery.builder()
                .categoryCode(category)
                .state(MessageState.DRAFT)
                .rowValid(1)
                .build());
        assertTrue(list.stream().anyMatch(item -> "分页命中标题".equals(item.getTitle())));
        assertTrue(messageRepository.page(MessageQuery.builder()
                .categoryCode(category).state(MessageState.PUBLISHED).rowValid(1).build()).isEmpty());
    }

    private MessageDo message(MessageState state, Instant publishTime, Instant expireTime,
                              List<String> targetAccountIds) {
        Instant now = Instant.now().truncatedTo(ChronoUnit.MILLIS);
        return MessageDo.builder()
                .categoryCode("VEHICLE")
                .title("标题")
                .content("正文")
                .templateCode("MC_REMOTE_OPERATION_RESULT")
                .source(MessageSource.API)
                .targetType(targetAccountIds == null ? MessageTargetType.ALL : MessageTargetType.LIST)
                .targetAccountIds(targetAccountIds)
                .messageState(state)
                .publishTime(publishTime)
                .expireTime(expireTime)
                .pushEnabled(false)
                .rowVersion(1)
                .rowValid(true)
                .createTime(now)
                .modifyTime(now)
                .build();
    }

}
