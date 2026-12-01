package net.hwyz.iov.cloud.edd.umr.service.domain.repository;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import net.hwyz.iov.cloud.edd.umr.service.BaseTest;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.PushRecordDo;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.PushState;
import net.hwyz.iov.cloud.edd.umr.service.domain.query.PushRecordQuery;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 投递记录仓库集成测试（真实 MySQL，事务回滚）。
 *
 * @author hwyz_leo
 */
class PushRecordRepositoryTest extends BaseTest {

    @Autowired
    private PushRecordRepository pushRecordRepository;

    @Test
    @DisplayName("幂等键：首次插入成功，重复插入返回 false 且不覆盖")
    void insertIdempotent() {
        PushRecordDo record = newRecord("OP-" + UUID.randomUUID());
        assertTrue(pushRecordRepository.insertIfAbsent(record));
        assertNotNull(record.getId());

        PushRecordDo duplicate = newRecord(record.getOperationId());
        duplicate.setTemplateCode("OTHER");
        assertFalse(pushRecordRepository.insertIfAbsent(duplicate));

        PushRecordDo existing = pushRecordRepository
                .getByIdempotentKey(record.getOperationId(), record.getEventType(), record.getTargetAccountId())
                .orElseThrow();
        assertEquals(record.getOperationId(), existing.getOperationId());
        assertEquals(record.getTemplateCode(), existing.getTemplateCode());
        assertEquals(PushState.PENDING, existing.getPushState());
    }

    @Test
    @DisplayName("状态机：PENDING→SENT 且 CAS 不可重复迁移")
    void markSentCas() {
        PushRecordDo record = newRecord("OP-" + UUID.randomUUID());
        assertTrue(pushRecordRepository.insertIfAbsent(record));

        Instant now = Instant.now();
        assertTrue(pushRecordRepository.markSent(record.getId(), record.getRowVersion(),
                "200", "msg-1", now, now));
        assertFalse(pushRecordRepository.markSent(record.getId(), record.getRowVersion(),
                "200", "msg-2", now, now));

        PushRecordDo sent = pushRecordRepository.getById(record.getId()).orElseThrow();
        assertEquals(PushState.SENT, sent.getPushState());
        assertEquals("msg-1", sent.getExternalMsgId());
        assertNotNull(sent.getSentTime());
        assertNotNull(sent.getFinishTime());
    }

    @Test
    @DisplayName("状态机：PENDING→FAILED 保留失败原因与外部码")
    void markFailed() {
        PushRecordDo record = newRecord("OP-" + UUID.randomUUID());
        assertTrue(pushRecordRepository.insertIfAbsent(record));
        assertTrue(pushRecordRepository.markFailed(record.getId(), record.getRowVersion(),
                "503", "CHANNEL_ERROR", Instant.now()));
        PushRecordDo failed = pushRecordRepository.getById(record.getId()).orElseThrow();
        assertEquals(PushState.FAILED, failed.getPushState());
        assertEquals("503", failed.getExternalCode());
        assertEquals("CHANNEL_ERROR", failed.getFailReason());
    }

    @Test
    @DisplayName("重试：安排退避 → CAS 抢占递增 retry_count → 不可重复抢占")
    void scheduleAndClaimRetry() {
        PushRecordDo record = newRecord("OP-" + UUID.randomUUID());
        assertTrue(pushRecordRepository.insertIfAbsent(record));

        Instant now = Instant.now();
        Instant next = now.plusSeconds(30);
        assertTrue(pushRecordRepository.scheduleRetry(record.getId(), record.getRowVersion(), 0,
                next, "503", "CHANNEL_ERROR"));

        PushRecordDo scheduled = pushRecordRepository.getById(record.getId()).orElseThrow();
        assertEquals(PushState.PENDING, scheduled.getPushState());
        assertTrue(scheduled.getNextRetryTime().isAfter(now));

        List<PushRecordDo> due = pushRecordRepository.findDueRetries(next.plusSeconds(1), 50);
        assertTrue(due.stream().anyMatch(item -> item.getId().equals(record.getId())));

        assertTrue(pushRecordRepository.claimRetry(record.getId(), scheduled.getRowVersion(), next.plusSeconds(1)));
        assertFalse(pushRecordRepository.claimRetry(record.getId(), scheduled.getRowVersion(), next.plusSeconds(1)));

        PushRecordDo claimed = pushRecordRepository.getById(record.getId()).orElseThrow();
        assertEquals(1, claimed.getRetryCount());
        assertEquals(null, claimed.getNextRetryTime());
    }

    @Test
    @DisplayName("MPT 分页：条件过滤下沉 SQL")
    void pageFilter() {
        String operationId = "OP-" + UUID.randomUUID();
        assertTrue(pushRecordRepository.insertIfAbsent(newRecord(operationId)));
        try {
            PageHelper.startPage(1, 10);
            List<PushRecordDo> list = pushRecordRepository.page(PushRecordQuery.builder()
                    .operationId(operationId)
                    .accountId("1000001")
                    .state(PushState.PENDING)
                    .beginTime(Instant.now().minusSeconds(60))
                    .endTime(Instant.now().plusSeconds(60))
                    .build());
            PageInfo<PushRecordDo> pageInfo = new PageInfo<>(list);
            assertEquals(1, pageInfo.getTotal());
            assertEquals(operationId, list.get(0).getOperationId());
        } finally {
            PageHelper.clearPage();
        }
    }

    @Test
    @DisplayName("模板引用检查：按 template_code 统计")
    void existsByTemplateCode() {
        String code = "TPL_" + UUID.randomUUID();
        PushRecordDo record = newRecord("OP-" + UUID.randomUUID());
        record.setTemplateCode(code);
        assertTrue(pushRecordRepository.insertIfAbsent(record));
        assertTrue(pushRecordRepository.existsByTemplateCode(code));
        assertFalse(pushRecordRepository.existsByTemplateCode(code + "_none"));
    }

    @Test
    @DisplayName("保留期清理：到期记录可查询并物理删除")
    void cleanupExpired() {
        PushRecordDo record = newRecord("OP-" + UUID.randomUUID());
        record.setExpireTime(Instant.now().minus(1, ChronoUnit.DAYS));
        assertTrue(pushRecordRepository.insertIfAbsent(record));

        Instant now = Instant.now();
        assertTrue(pushRecordRepository.countExpired(now) >= 1);
        List<Long> ids = pushRecordRepository.findExpiredIds(now, 500);
        assertTrue(ids.contains(record.getId()));
        assertTrue(pushRecordRepository.deleteByIds(ids) >= 1);
        assertTrue(pushRecordRepository.getById(record.getId()).isEmpty());
    }

    private PushRecordDo newRecord(String operationId) {
        Instant now = Instant.now();
        return PushRecordDo.builder()
                .operationId(operationId)
                .eventType("REMOTE_OPERATION_SUCCEEDED")
                .targetAccountId("1000001")
                .bizKey("")
                .templateCode("REMOTE_OPERATION_SUCCEEDED")
                .pushState(PushState.PENDING)
                .retryCount(0)
                .retentionDays(90)
                .expireTime(now.plus(90, ChronoUnit.DAYS))
                .createTime(now)
                .rowVersion(1)
                .rowValid(true)
                .build();
    }

}
