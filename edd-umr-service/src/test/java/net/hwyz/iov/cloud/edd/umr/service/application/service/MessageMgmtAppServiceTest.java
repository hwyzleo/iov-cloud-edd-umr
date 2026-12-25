package net.hwyz.iov.cloud.edd.umr.service.application.service;

import net.hwyz.iov.cloud.edd.umr.service.BaseTest;
import net.hwyz.iov.cloud.edd.umr.service.application.dto.cmd.MessageMgmtCmd;
import net.hwyz.iov.cloud.edd.umr.service.application.dto.result.MessageResult;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.MessageCategoryDo;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.MessageState;
import net.hwyz.iov.cloud.edd.umr.service.domain.repository.MessageCategoryRepository;
import net.hwyz.iov.cloud.edd.umr.service.domain.repository.MessageRepository;
import net.hwyz.iov.cloud.framework.common.exception.BusinessException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * MPT 消息管理集成测试（草稿、发布、撤回、删除与白名单校验）。
 *
 * @author hwyz_leo
 */
class MessageMgmtAppServiceTest extends BaseTest {

    @Autowired
    private MessageMgmtAppService messageMgmtAppService;
    @Autowired
    private MessageMobileAppService messageMobileAppService;
    @Autowired
    private MessageCategoryRepository messageCategoryRepository;
    @Autowired
    private MessageRepository messageRepository;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    @MockBean
    private PushAppService pushAppService;

    @Test
    @DisplayName("TC-004-07：DRAFT 不可见 → 发布后指定账号可见 → 撤回后不可见")
    void draftPublishRevoke() {
        String categoryCode = createCategory();
        String accountId = "acc-" + UUID.randomUUID();
        Long id = messageMgmtAppService.create(cmd(categoryCode, "LIST", List.of(accountId)));

        MessageResult draft = messageMgmtAppService.get(id);
        assertEquals(MessageState.DRAFT.name(), draft.getState());
        assertEquals(0, messageMobileAppService.page(accountId, null, 20, null).getItems().size());

        messageMgmtAppService.publish(id, null, "tester");
        MessageResult published = messageMgmtAppService.get(id);
        assertEquals(MessageState.PUBLISHED.name(), published.getState());
        assertTrue(published.getPublishTime() != null);
        assertEquals(1, messageMobileAppService.page(accountId, null, 20, null).getItems().size());

        messageMgmtAppService.revoke(id, null, "tester");
        assertEquals(MessageState.REVOKED.name(), messageMgmtAppService.get(id).getState());
        assertEquals(0, messageMobileAppService.page(accountId, null, 20, null).getItems().size());
        assertEquals(1, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM tb_message WHERE id = ? AND row_valid = 1", Integer.class, id));
    }

    @Test
    @DisplayName("编辑与删除仅允许 DRAFT")
    void editAndRemoveOnlyDraft() {
        String categoryCode = createCategory();
        Long id = messageMgmtAppService.create(cmd(categoryCode, "ALL", null));
        MessageResult draft = messageMgmtAppService.get(id);

        MessageMgmtCmd update = cmd(categoryCode, "ALL", null);
        update.setId(id);
        update.setRowVersion(draft.getRowVersion());
        update.setParams(Map.of("operationName", "远程开锁", "state", "SUCCEEDED",
                "occurredAt", "2026-12-02T09:00:00Z"));
        assertEquals(1, messageMgmtAppService.update(update));
        assertTrue(messageMgmtAppService.get(id).getContent().contains("远程开锁"));

        messageMgmtAppService.publish(id, null, "tester");
        MessageResult published = messageMgmtAppService.get(id);
        MessageMgmtCmd afterPublish = cmd(categoryCode, "ALL", null);
        afterPublish.setId(id);
        afterPublish.setRowVersion(published.getRowVersion());
        assertThrows(BusinessException.class, () -> messageMgmtAppService.update(afterPublish));
        assertThrows(BusinessException.class, () -> messageMgmtAppService.remove(new Long[]{id}, "tester"));

        Long draftId = messageMgmtAppService.create(cmd(categoryCode, "ALL", null));
        assertEquals(1, messageMgmtAppService.remove(new Long[]{draftId}, "tester"));
        assertEquals(0, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM tb_message WHERE id = ? AND row_valid = 1", Integer.class, draftId));
    }

    @Test
    @DisplayName("TC-004-08：deepLink 与 params 白名单校验失败即零落库")
    void invalidCompositionPersistsNothing() {
        String categoryCode = createCategory();
        MessageMgmtCmd badDeepLink = cmd(categoryCode, "ALL", null);
        badDeepLink.setDeepLink("http://app.example.com/message");
        assertThrows(BusinessException.class, () -> messageMgmtAppService.create(badDeepLink));

        MessageMgmtCmd badParams = cmd(categoryCode, "ALL", null);
        badParams.setParams(Map.of("operationName", "x", "state", "SUCCEEDED", "occurredAt", "2026-12-02T08:00:00Z",
                "extra", "v"));
        assertThrows(BusinessException.class, () -> messageMgmtAppService.create(badParams));

        MessageMgmtCmd badBizParams = cmd(categoryCode, "ALL", null);
        badBizParams.setBizParams(Map.of("notDeclared", "v"));
        assertThrows(BusinessException.class, () -> messageMgmtAppService.create(badBizParams));

        MessageMgmtCmd badTarget = cmd(categoryCode, "LIST", List.of());
        assertThrows(BusinessException.class, () -> messageMgmtAppService.create(badTarget));

        assertEquals(0, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM tb_message WHERE category_code = ?", Integer.class, categoryCode));
    }

    @Test
    @DisplayName("MPT 发布 LIST + 同时推送：逐账号触发推送并回填 push_record_id")
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void publishListWithPushTriggersPushAndBackfillsRecordId() {
        String categoryCode = createCategory();
        String accountA = "acc-" + UUID.randomUUID();
        String accountB = "acc-" + UUID.randomUUID();
        Long id = null;
        try {
            MessageMgmtCmd create = cmd(categoryCode, "LIST", List.of(accountA, accountB));
            create.setPushEnabled(true);
            create.setPushTemplateCode("MESSAGE_CENTER_NOTIFY");
            id = messageMgmtAppService.create(create);
            Long messageId = id;
            when(pushAppService.pushMessageCenter(eq(accountA), eq(messageId), eq(categoryCode),
                    eq("MESSAGE_CENTER_NOTIFY"), any())).thenReturn(Optional.of(9001L));
            when(pushAppService.pushMessageCenter(eq(accountB), eq(messageId), eq(categoryCode),
                    eq("MESSAGE_CENTER_NOTIFY"), any())).thenReturn(Optional.of(9002L));

            assertEquals(1, messageMgmtAppService.publish(messageId, null, "tester"));

            assertEquals(MessageState.PUBLISHED.name(), messageMgmtAppService.get(messageId).getState());
            assertEquals(9001L, jdbcTemplate.queryForObject(
                    "SELECT push_record_id FROM tb_message_recipient WHERE message_id = ? AND account_id = ?",
                    Long.class, messageId, accountA));
            assertEquals(9002L, jdbcTemplate.queryForObject(
                    "SELECT push_record_id FROM tb_message_recipient WHERE message_id = ? AND account_id = ?",
                    Long.class, messageId, accountB));
            verify(pushAppService).pushMessageCenter(eq(accountA), eq(messageId), eq(categoryCode),
                    eq("MESSAGE_CENTER_NOTIFY"), any());
            verify(pushAppService).pushMessageCenter(eq(accountB), eq(messageId), eq(categoryCode),
                    eq("MESSAGE_CENTER_NOTIFY"), any());
        } finally {
            if (id != null) {
                jdbcTemplate.update("DELETE FROM tb_message_recipient WHERE message_id = ?", id);
                jdbcTemplate.update("DELETE FROM tb_message WHERE id = ?", id);
            }
            jdbcTemplate.update("DELETE FROM tb_message_category WHERE code = ?", categoryCode);
        }
    }

    @Test
    @DisplayName("MPT 发布 targetType=ALL + 同时推送：发布成功且跳过推送")
    void publishAllWithPushSkipsPush() {
        String categoryCode = createCategory();
        MessageMgmtCmd create = cmd(categoryCode, "ALL", null);
        create.setPushEnabled(true);
        create.setPushTemplateCode("MESSAGE_CENTER_NOTIFY");
        Long id = messageMgmtAppService.create(create);

        assertEquals(1, messageMgmtAppService.publish(id, null, "tester"));

        assertEquals(MessageState.PUBLISHED.name(), messageMgmtAppService.get(id).getState());
        verify(pushAppService, never()).pushMessageCenter(any(), any(), any(), any(), any());
    }

    private MessageMgmtCmd cmd(String categoryCode, String targetType, List<String> targetAccounts) {
        return MessageMgmtCmd.builder()
                .categoryCode(categoryCode)
                .templateCode("MC_REMOTE_OPERATION_RESULT")
                .params(Map.of("operationName", "远程锁车", "state", "SUCCEEDED",
                        "occurredAt", "2026-12-02T08:00:00Z"))
                .deepLink("iovapp://message/detail")
                .bizParams(Map.of("operationName", "远程锁车"))
                .targetType(targetType)
                .targetAccountIds(targetAccounts)
                .ttlDays(30)
                .operator("tester")
                .build();
    }

    private String createCategory() {
        String code = "TC" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        Instant now = Instant.now().truncatedTo(ChronoUnit.MILLIS);
        messageCategoryRepository.save(MessageCategoryDo.builder()
                .code(code).name("测试分类").sort(0)
                .rowVersion(1).rowValid(true)
                .createTime(now).createBy("tester").modifyTime(now).modifyBy("tester")
                .build());
        return code;
    }

}
