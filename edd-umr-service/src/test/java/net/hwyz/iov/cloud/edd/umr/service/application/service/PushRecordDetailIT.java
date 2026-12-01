package net.hwyz.iov.cloud.edd.umr.service.application.service;

import com.github.pagehelper.PageHelper;
import net.hwyz.iov.cloud.edd.umr.service.BaseTest;
import net.hwyz.iov.cloud.edd.umr.service.application.dto.result.PushRecordResult;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.PushRecordDo;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.PushState;
import net.hwyz.iov.cloud.edd.umr.service.domain.query.PushRecordQuery;
import net.hwyz.iov.cloud.edd.umr.service.domain.repository.PushRecordRepository;
import net.hwyz.iov.cloud.framework.common.bean.PageResult;
import net.hwyz.iov.cloud.framework.common.exception.BusinessException;
import net.hwyz.iov.cloud.framework.common.exception.CommonErrorCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 投递记录详情集成测试（真实 MySQL，事务回滚）。
 *
 * @author hwyz_leo
 */
class PushRecordDetailIT extends BaseTest {

    @Autowired
    private PushRecordAppService pushRecordAppService;
    @Autowired
    private PushRecordRepository pushRecordRepository;

    @Test
    @DisplayName("详情：按 id 查询与分页字段完全一致，且不含敏感字段")
    void detailMatchesPage() {
        String operationId = "IT-DETAIL-" + UUID.randomUUID();
        PushRecordDo record = newRecord(operationId);
        assertTrue(pushRecordRepository.insertIfAbsent(record));
        assertNotNull(record.getId());

        PushRecordResult pageItem;
        try {
            PageHelper.startPage(1, 10);
            PageResult<PushRecordResult> page = pushRecordAppService.page(PushRecordQuery.builder()
                    .operationId(operationId)
                    .build());
            assertEquals(1, page.getItems().size());
            pageItem = page.getItems().get(0);
        } finally {
            PageHelper.clearPage();
        }

        assertNotNull(pageItem.getId());
        assertEquals(record.getId(), pageItem.getId());
        PushRecordResult detail = pushRecordAppService.get(pageItem.getId());
        assertEquals(pageItem, detail);
        assertEquals("LSV*********0001", detail.getVinMasked());
    }

    @Test
    @DisplayName("详情：清理后记录不存在返回明确失败")
    void detailMissingAfterCleanup() {
        String operationId = "IT-DETAIL-" + UUID.randomUUID();
        PushRecordDo record = newRecord(operationId);
        assertTrue(pushRecordRepository.insertIfAbsent(record));

        assertTrue(pushRecordRepository.deleteByIds(List.of(record.getId())) >= 1);
        assertTrue(pushRecordRepository.getById(record.getId()).isEmpty());

        BusinessException exception = assertThrows(BusinessException.class,
                () -> pushRecordAppService.get(record.getId()));
        assertEquals(CommonErrorCode.RESOURCE_NOT_FOUND, exception.getErrorCode());
    }

    @Test
    @DisplayName("详情：不存在的 id 返回明确失败")
    void detailMissing() {
        BusinessException exception = assertThrows(BusinessException.class,
                () -> pushRecordAppService.get(Long.MAX_VALUE));
        assertEquals(CommonErrorCode.RESOURCE_NOT_FOUND, exception.getErrorCode());
    }

    private PushRecordDo newRecord(String operationId) {
        Instant now = Instant.now();
        return PushRecordDo.builder()
                .operationId(operationId)
                .eventType("REMOTE_OPERATION_SUCCEEDED")
                .targetAccountId("1000001")
                .bizKey("")
                .templateCode("REMOTE_OPERATION_SUCCEEDED")
                .vinMasked("LSV*********0001")
                .vinHash("hash-must-not-be-returned")
                .pushState(PushState.PENDING)
                .retryCount(0)
                .extrasDigest("digest")
                .extrasKeys("operationId,state")
                .occurredAt(now)
                .retentionDays(90)
                .expireTime(now.plus(90, ChronoUnit.DAYS))
                .description("internal only")
                .createTime(now)
                .rowVersion(1)
                .rowValid(true)
                .build();
    }

}
