package net.hwyz.iov.cloud.edd.umr.service.domain.repository;

import net.hwyz.iov.cloud.edd.umr.service.BaseTest;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.MpMsgTemplateDo;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.MessageVo;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.NotificationVo;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 手机消息模板领域仓库接口测试类
 * <p>
 * 每个用例使用独立的模板代码，避免依赖（也不污染）既有种子数据；
 * 基类开启事务 + 回滚，用例结束后数据不落库。
 *
 * @author hwyz_leo
 */
public class MpMsgTemplateRepositoryTest extends BaseTest {

    private static final String NOTIFICATION_TEMPLATE_CODE = "MP_TEST_NOTIFY";
    private static final String MESSAGE_TEMPLATE_CODE = "MP_TEST_MESSAGE";

    @Autowired
    private MpMsgTemplateRepository mpMsgTemplateRepository;

    @Test
    @DisplayName("保存-通知模板")
    public void testSave_notification() {
        MpMsgTemplateDo template = MpMsgTemplateDo.builder()
                .name("测试通知")
                .code(NOTIFICATION_TEMPLATE_CODE)
                .notification(NotificationVo.builder().alert("测试操作成功").build())
                .build();
        template.init();
        mpMsgTemplateRepository.save(template);

        MpMsgTemplateDo saved = mpMsgTemplateRepository.getByCode(NOTIFICATION_TEMPLATE_CODE).orElseThrow();
        assertNotNull(saved.getNotification());
        assertEquals("测试操作成功", saved.getNotification().getAlert());
    }

    @Test
    @DisplayName("乐观锁：旧版本更新失败，新版本成功")
    public void testUpdate_rowVersion() {
        MpMsgTemplateDo template = MpMsgTemplateDo.builder()
                .name("乐观锁模板")
                .code("MP_TEST_VERSION")
                .type("MP")
                .msgTitle("标题")
                .msgContent("内容")
                .msgConfig("{\"isNotification\":true,\"isMessage\":true}")
                .build();
        template.init();
        assertTrue(mpMsgTemplateRepository.save(template));
        MpMsgTemplateDo saved = mpMsgTemplateRepository.getByCode("MP_TEST_VERSION").orElseThrow();

        MpMsgTemplateDo update = MpMsgTemplateDo.builder()
                .id(saved.getId())
                .name("乐观锁模板2")
                .code(saved.getCode())
                .type("MP")
                .msgTitle("标题2")
                .msgContent("内容2")
                .msgConfig("{\"isNotification\":true,\"isMessage\":true}")
                .rowVersion(saved.getRowVersion())
                .modifyBy("tester")
                .build();
        assertTrue(mpMsgTemplateRepository.update(update));

        MpMsgTemplateDo stale = MpMsgTemplateDo.builder()
                .id(saved.getId())
                .name("旧版本覆盖")
                .code(saved.getCode())
                .type("MP")
                .msgTitle("标题3")
                .msgContent("内容3")
                .msgConfig("{\"isNotification\":true}")
                .rowVersion(saved.getRowVersion())
                .modifyBy("tester")
                .build();
        assertFalse(mpMsgTemplateRepository.update(stale));
        assertEquals("乐观锁模板2", mpMsgTemplateRepository.getById(saved.getId()).orElseThrow().getName());
    }

    @Test
    @DisplayName("逻辑删除：row_valid=0 后不再参与推送读取，但 code 仍占用")
    public void testDelete_logical() {
        MpMsgTemplateDo template = MpMsgTemplateDo.builder()
                .name("待删除模板")
                .code("MP_TEST_DELETE")
                .type("MP")
                .msgTitle("标题")
                .msgContent("内容")
                .msgConfig("{\"isNotification\":true}")
                .build();
        template.init();
        assertTrue(mpMsgTemplateRepository.save(template));
        Long id = template.getId();

        assertEquals(1, mpMsgTemplateRepository.deleteByIds(List.of(id), "tester"));
        assertTrue(mpMsgTemplateRepository.getByCode("MP_TEST_DELETE").isEmpty());
        assertTrue(mpMsgTemplateRepository.existsByCode("MP_TEST_DELETE", null));
        assertEquals(Boolean.FALSE, mpMsgTemplateRepository.getById(id).orElseThrow().getRowValid());
    }

    @Test
    @DisplayName("分页：条件过滤与物理分页保留 total")
    public void testPage_physical() {
        for (int i = 1; i <= 2; i++) {
            MpMsgTemplateDo template = MpMsgTemplateDo.builder()
                    .name("分页测试模板")
                    .code("MP_TEST_PAGE_" + i)
                    .type("MP")
                    .msgTitle("标题")
                    .msgContent("内容")
                    .msgConfig("{\"isNotification\":true}")
                    .build();
            template.init();
            assertTrue(mpMsgTemplateRepository.save(template));
        }
        com.github.pagehelper.PageHelper.startPage(1, 1);
        try {
            List<MpMsgTemplateDo> list = mpMsgTemplateRepository.page(null, "分页测试模板", "MP", 1);
            com.github.pagehelper.PageInfo<MpMsgTemplateDo> pageInfo = new com.github.pagehelper.PageInfo<>(list);
            assertTrue(pageInfo.getTotal() >= 2);
            assertTrue(list.size() <= 1);
        } finally {
            com.github.pagehelper.PageHelper.clearPage();
        }
    }

    @Test
    @DisplayName("保存-自定义消息模板")
    public void testSave_message() {
        MpMsgTemplateDo template = MpMsgTemplateDo.builder()
                .name("测试消息")
                .code(MESSAGE_TEMPLATE_CODE)
                .message(MessageVo.builder().title("测试消息标题").msgContent("测试消息内容").build())
                .build();
        template.init();
        mpMsgTemplateRepository.save(template);

        MpMsgTemplateDo saved = mpMsgTemplateRepository.getByCode(MESSAGE_TEMPLATE_CODE).orElseThrow();
        assertNotNull(saved.getMessage());
        assertEquals("测试消息内容", saved.getMessage().getMsgContent());
    }

}
