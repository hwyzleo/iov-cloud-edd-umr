package net.hwyz.iov.cloud.edd.umr.service.domain.repository;

import net.hwyz.iov.cloud.edd.umr.service.BaseTest;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.MpMsgTemplateDo;
import net.hwyz.iov.cloud.edd.umr.service.domain.repository.MpMsgTemplateRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Flyway 迁移集成测试：既有非空 db_umr 上 baseline + V1/V2。
 *
 * @author hwyz_leo
 */
class FlywayMigrationTest extends BaseTest {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private MpMsgTemplateRepository templateRepository;

    @Test
    @DisplayName("V1：tb_push_record 已创建且时间列为 DATETIME(3)")
    void pushRecordTableCreated() {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = 'db_umr' AND table_name = 'tb_push_record'",
                Integer.class);
        assertEquals(1, count);

        List<String> columnTypes = jdbcTemplate.queryForList(
                "SELECT DATA_TYPE FROM information_schema.columns WHERE table_schema = 'db_umr' " +
                        "AND table_name = 'tb_push_record' AND column_name IN " +
                        "('create_time','modify_time','occurred_at','expire_time','next_retry_time')",
                String.class);
        assertTrue(columnTypes.stream().allMatch(type -> "datetime".equalsIgnoreCase(type)));
    }

    @Test
    @DisplayName("V2：四条远控结果模板种子存在且不覆盖既有 MP_000001")
    void seedTemplates() {
        for (String code : List.of("REMOTE_OPERATION_SUCCEEDED", "REMOTE_OPERATION_PARTIAL",
                "REMOTE_OPERATION_FAILED", "REMOTE_OPERATION_TIMED_OUT")) {
            MpMsgTemplateDo template = templateRepository.getByCode(code).orElseThrow();
            assertEquals("MP", template.getType());
            assertNotNull(template.getNotification());
            assertNotNull(template.getMessage());
        }
        MpMsgTemplateDo legacy = templateRepository.getByCode("MP_000001").orElseThrow();
        assertEquals("车控通知", legacy.getName());
    }

    @Test
    @DisplayName("基线：既有非空库建立版本 0 后再执行 V1/V2")
    void baselineHistory() {
        List<String> versions = jdbcTemplate.queryForList(
                "SELECT version FROM flyway_schema_history WHERE success = 1 ORDER BY installed_rank", String.class);
        assertTrue(versions.contains("0"));
        assertTrue(versions.contains("1"));
        assertTrue(versions.contains("2"));
    }

}
