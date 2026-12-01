package net.hwyz.iov.cloud.edd.umr.service.infrastructure.scheduler;

import net.hwyz.iov.cloud.edd.umr.service.application.service.PushAppService;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.PushRecordDo;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.PushState;
import net.hwyz.iov.cloud.edd.umr.service.domain.repository.PushRecordRepository;
import net.hwyz.iov.cloud.edd.umr.service.infrastructure.config.PushRecordProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PushRetrySchedulerTest {

    private static final Instant NOW = Instant.parse("2026-12-01T00:00:00Z");

    @Mock
    private PushRecordRepository repository;
    @Mock
    private PushAppService pushAppService;

    private PushRecordProperties properties;
    private PushRetryScheduler scheduler;

    @BeforeEach
    void setUp() {
        properties = new PushRecordProperties();
        properties.getRetry().setBatchSize(50);
        scheduler = new PushRetryScheduler(repository, pushAppService, properties,
                Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    @DisplayName("CAS 抢占成功后才重试")
    void claimThenRetry() {
        PushRecordDo due = record();
        PushRecordDo claimed = record();
        claimed.setRetryCount(1);
        claimed.setRowVersion(2);
        when(repository.findDueRetries(NOW, 50)).thenReturn(List.of(due));
        when(repository.claimRetry(due.getId(), due.getRowVersion(), NOW)).thenReturn(true);
        when(repository.getById(due.getId())).thenReturn(Optional.of(claimed));

        scheduler.scan();

        verify(pushAppService).retry(claimed);
    }

    @Test
    @DisplayName("CAS 抢占失败不投递")
    void claimFailed() {
        PushRecordDo due = record();
        when(repository.findDueRetries(NOW, 50)).thenReturn(List.of(due));
        when(repository.claimRetry(due.getId(), due.getRowVersion(), NOW)).thenReturn(false);

        scheduler.scan();

        verify(pushAppService, never()).retry(any());
    }

    @Test
    @DisplayName("总开关关闭：不扫描")
    void disabled() {
        properties.setEnabled(false);
        scheduler.scan();
        verify(repository, never()).findDueRetries(any(), eq(50));
    }

    private PushRecordDo record() {
        return PushRecordDo.builder()
                .id(1L)
                .operationId("OP-1")
                .eventType("REMOTE_OPERATION_SUCCEEDED")
                .targetAccountId("1000001")
                .templateCode("REMOTE_OPERATION_SUCCEEDED")
                .pushState(PushState.PENDING)
                .retryCount(0)
                .rowVersion(1)
                .build();
    }

}
