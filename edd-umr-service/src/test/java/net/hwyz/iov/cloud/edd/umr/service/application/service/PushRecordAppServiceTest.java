package net.hwyz.iov.cloud.edd.umr.service.application.service;

import com.github.pagehelper.Page;
import net.hwyz.iov.cloud.edd.umr.service.adapter.web.vo.MptPushRecordVo;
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
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.lang.reflect.Field;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * MPT 投递记录查询应用服务单元测试。
 *
 * @author hwyz_leo
 */
@ExtendWith(MockitoExtension.class)
class PushRecordAppServiceTest {

    private static final Set<String> FORBIDDEN_FIELDS = Set.of(
            "vinHash", "vin_hash", "vin", "pushToken", "extras", "extrasDigest", "extrasKeys",
            "description", "rowValid", "rowVersion", "hmacKey");

    @Mock
    private PushRecordRepository pushRecordRepository;

    @Test
    @DisplayName("分页：每条记录装配数据库 id，且保留分页信息")
    void pageAssemblesId() {
        PushRecordAppService service = new PushRecordAppService(pushRecordRepository);
        PushRecordDo record = newRecord(101L);
        Page<PushRecordDo> page = new Page<>(2, 20);
        page.setTotal(41);
        page.add(record);
        when(pushRecordRepository.page(any(PushRecordQuery.class))).thenReturn(page);

        PageResult<PushRecordResult> result = service.page(PushRecordQuery.builder().build());

        assertEquals(1, result.getItems().size());
        assertEquals(101L, result.getItems().get(0).getId());
        assertEquals(41L, result.getTotal());
        assertEquals(2, result.getPage());
        assertEquals(20, result.getSize());
    }

    @Test
    @DisplayName("详情：命中记录并按白名单字段装配")
    void getHit() {
        PushRecordAppService service = new PushRecordAppService(pushRecordRepository);
        PushRecordDo record = newRecord(202L);
        when(pushRecordRepository.getById(202L)).thenReturn(Optional.of(record));

        PushRecordResult result = service.get(202L);

        assertEquals(202L, result.getId());
        assertEquals("OP-1", result.getOperationId());
        assertEquals("1000001", result.getAccountId());
        assertEquals(PushState.SENT.name(), result.getState());
        assertEquals("LSV*********0001", result.getVinMasked());
        verify(pushRecordRepository).getById(202L);
    }

    @Test
    @DisplayName("详情：记录不存在（含保留期清理后）返回明确失败")
    void getMissing() {
        PushRecordAppService service = new PushRecordAppService(pushRecordRepository);
        when(pushRecordRepository.getById(303L)).thenReturn(Optional.empty());

        BusinessException exception = assertThrows(BusinessException.class, () -> service.get(303L));

        assertSame(CommonErrorCode.RESOURCE_NOT_FOUND, exception.getErrorCode());
        assertEquals("投递记录不存在", exception.getMessage());
    }

    @Test
    @DisplayName("详情：只读模型不含 VIN 明文/哈希、pushToken、extras 原文等敏感字段")
    void sensitiveFieldsAbsent() {
        assertTrue(fieldNames(PushRecordResult.class).contains("id"));
        assertNoForbiddenFields(PushRecordResult.class);
        assertNoForbiddenFields(MptPushRecordVo.class);
    }

    private void assertNoForbiddenFields(Class<?> type) {
        List<String> forbidden = fieldNames(type).stream()
                .filter(FORBIDDEN_FIELDS::contains)
                .collect(Collectors.toList());
        assertTrue(forbidden.isEmpty(), type.getSimpleName() + " 含敏感字段: " + forbidden);
    }

    private Set<String> fieldNames(Class<?> type) {
        return Arrays.stream(type.getDeclaredFields())
                .map(Field::getName)
                .collect(Collectors.toSet());
    }

    private PushRecordDo newRecord(Long id) {
        Instant now = Instant.now();
        return PushRecordDo.builder()
                .id(id)
                .operationId("OP-1")
                .eventType("REMOTE_OPERATION_SUCCEEDED")
                .targetAccountId("1000001")
                .bizKey("")
                .templateCode("REMOTE_OPERATION_SUCCEEDED")
                .vinMasked("LSV*********0001")
                .vinHash("hash-should-never-be-returned")
                .pushState(PushState.SENT)
                .retryCount(1)
                .externalCode("200")
                .externalMsgId("msg-1")
                .extrasDigest("digest")
                .extrasKeys("operationId,state")
                .occurredAt(now)
                .retentionDays(90)
                .expireTime(now.plusSeconds(86400))
                .sentTime(now)
                .finishTime(now)
                .description("internal")
                .createTime(now)
                .rowVersion(2)
                .rowValid(true)
                .build();
    }

}
