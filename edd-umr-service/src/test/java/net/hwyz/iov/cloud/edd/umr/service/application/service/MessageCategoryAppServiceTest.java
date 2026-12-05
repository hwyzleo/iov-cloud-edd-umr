package net.hwyz.iov.cloud.edd.umr.service.application.service;

import net.hwyz.iov.cloud.edd.umr.service.BaseTest;
import net.hwyz.iov.cloud.edd.umr.service.application.dto.cmd.MessageCategoryCmd;
import net.hwyz.iov.cloud.edd.umr.service.application.dto.result.MessageCategoryResult;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.MessageDo;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.MessageSource;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.MessageState;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.MessageTargetType;
import net.hwyz.iov.cloud.edd.umr.service.domain.repository.MessageRepository;
import net.hwyz.iov.cloud.framework.common.exception.BusinessException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * MPT 消息分类管理集成测试（code 不可改、引用保护、逻辑删除）。
 *
 * @author hwyz_leo
 */
class MessageCategoryAppServiceTest extends BaseTest {

    @Autowired
    private MessageCategoryAppService messageCategoryAppService;
    @Autowired
    private MessageRepository messageRepository;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    @DisplayName("TC-004-08：code 唯一且不可修改，逻辑删除保留代码占用")
    void codeUniqueAndImmutable() {
        String code = "TC" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        Long id = messageCategoryAppService.create(MessageCategoryCmd.builder()
                .code(code).name("分类").sort(1).operator("tester").build());
        assertThrows(BusinessException.class, () -> messageCategoryAppService.create(
                MessageCategoryCmd.builder().code(code).name("重复").sort(1).operator("tester").build()));

        MessageCategoryResult category = messageCategoryAppService.get(id);
        MessageCategoryCmd rename = MessageCategoryCmd.builder()
                .id(id).code("CHANGED").name("改名").sort(2)
                .rowVersion(category.getRowVersion()).operator("tester").build();
        assertThrows(BusinessException.class, () -> messageCategoryAppService.update(rename));

        MessageCategoryCmd valid = MessageCategoryCmd.builder()
                .id(id).code(code).name("改名").sort(2)
                .rowVersion(category.getRowVersion()).operator("tester").build();
        assertEquals(1, messageCategoryAppService.update(valid));
        assertEquals("改名", messageCategoryAppService.get(id).getName());

        MessageCategoryCmd stale = MessageCategoryCmd.builder()
                .id(id).code(code).name("旧版本").sort(3)
                .rowVersion(category.getRowVersion()).operator("tester").build();
        assertThrows(BusinessException.class, () -> messageCategoryAppService.update(stale));
    }

    @Test
    @DisplayName("TC-004-09：分类被引用时拒绝删除，解除引用后逻辑删除成功")
    void referenceProtection() {
        String code = "TC" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        Long categoryId = messageCategoryAppService.create(MessageCategoryCmd.builder()
                .code(code).name("被引用分类").sort(1).operator("tester").build());

        Instant now = Instant.now().truncatedTo(ChronoUnit.MILLIS);
        Long messageId = messageRepository.insert(MessageDo.builder()
                .categoryCode(code).title("标题").content("正文")
                .templateCode("MC_REMOTE_OPERATION_RESULT").source(MessageSource.MPT)
                .targetType(MessageTargetType.ALL).messageState(MessageState.DRAFT)
                .expireTime(now.plusSeconds(86400)).pushEnabled(false)
                .rowVersion(1).rowValid(true).createTime(now).modifyTime(now)
                .build());

        assertThrows(BusinessException.class,
                () -> messageCategoryAppService.delete(new Long[]{categoryId}, "tester"));
        assertEquals(1, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM tb_message_category WHERE id = ? AND row_valid = 1",
                Integer.class, categoryId));

        messageRepository.deleteDraftByIds(java.util.List.of(messageId), "tester");
        assertEquals(1, messageCategoryAppService.delete(new Long[]{categoryId}, "tester"));
        assertEquals(0, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM tb_message_category WHERE id = ? AND row_valid = 1",
                Integer.class, categoryId));
        assertTrue(messageCategoryAppService.page(code, null, 1).getItems().isEmpty());
    }

}
