package net.hwyz.iov.cloud.edd.umr.service.domain.repository;

import net.hwyz.iov.cloud.edd.umr.service.BaseTest;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.MessageCategoryDo;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 消息分类仓库集成测试（事务回滚）。
 *
 * @author hwyz_leo
 */
class MessageCategoryRepositoryTest extends BaseTest {

    @Autowired
    private MessageCategoryRepository messageCategoryRepository;

    @Test
    @DisplayName("新增/按代码查询/按主键查询")
    void saveAndQuery() {
        String code = "TC" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        MessageCategoryDo category = category(code, "测试分类", 5);
        assertTrue(messageCategoryRepository.save(category));

        MessageCategoryDo byCode = messageCategoryRepository.getByCode(code).orElseThrow();
        assertEquals("测试分类", byCode.getName());
        assertEquals(5, byCode.getSort());
        assertEquals(byCode.getId(), messageCategoryRepository.getById(byCode.getId()).orElseThrow().getId());
        assertTrue(messageCategoryRepository.existsByCode(code, null));
        assertFalse(messageCategoryRepository.existsByCode(code, byCode.getId()));
    }

    @Test
    @DisplayName("乐观锁：旧版本更新失败，新版本成功且 code 不可改")
    void updateCas() {
        String code = "TC" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        MessageCategoryDo category = category(code, "初始名称", 1);
        messageCategoryRepository.save(category);

        category.setName("新名称");
        category.setSort(9);
        category.setRowVersion(1);
        category.setModifyBy("tester");
        category.setModifyTime(Instant.now().truncatedTo(ChronoUnit.MILLIS));
        assertTrue(messageCategoryRepository.update(category));

        MessageCategoryDo loaded = messageCategoryRepository.getByCode(code).orElseThrow();
        assertEquals("新名称", loaded.getName());
        assertEquals(9, loaded.getSort());

        MessageCategoryDo stale = category(code, "旧版本", 1);
        stale.setId(loaded.getId());
        stale.setRowVersion(1);
        assertFalse(messageCategoryRepository.update(stale));
    }

    @Test
    @DisplayName("批量逻辑删除后有效查询为空，代码仍占用")
    void logicalDelete() {
        String code = "TC" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        MessageCategoryDo category = category(code, "待删除", 0);
        messageCategoryRepository.save(category);

        assertEquals(1, messageCategoryRepository.deleteByIds(List.of(category.getId()), "tester"));
        assertTrue(messageCategoryRepository.getByCode(code).isEmpty());
        assertTrue(messageCategoryRepository.existsByCode(code, null));
    }

    private MessageCategoryDo category(String code, String name, int sort) {
        Instant now = Instant.now().truncatedTo(ChronoUnit.MILLIS);
        return MessageCategoryDo.builder()
                .code(code)
                .name(name)
                .sort(sort)
                .rowVersion(1)
                .rowValid(true)
                .createTime(now)
                .createBy("tester")
                .modifyTime(now)
                .modifyBy("tester")
                .build();
    }

}
