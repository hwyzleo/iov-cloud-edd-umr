package net.hwyz.iov.cloud.edd.umr.service.infrastructure.scheduler;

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

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PushRecordCleanupSchedulerTest {

    private static final Instant NOW = Instant.parse("2026-12-01T00:00:00Z");

    @Mock
    private PushRecordRepository repository;

    private PushRecordProperties properties;
    private PushRecordCleanupScheduler scheduler;

    @BeforeEach
    void setUp() {
        properties = new PushRecordProperties();
        properties.getCleanup().setBatchSize(500);
        properties.getCleanup().setMaxBatchesPerRun(20);
        scheduler = new PushRecordCleanupScheduler(repository, properties, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    @DisplayName("dry-run：仅计数不删除")
    void dryRun() {
        properties.getCleanup().setDryRun(true);
        when(repository.countExpired(NOW)).thenReturn(7L);
        scheduler.cleanup();
        verify(repository, never()).deleteByIds(any());
    }

    @Test
    @DisplayName("批量删除直到无到期记录")
    void batchDelete() {
        when(repository.findExpiredIds(NOW, 500))
                .thenReturn(List.of(1L, 2L))
                .thenReturn(List.of());
        when(repository.deleteByIds(List.of(1L, 2L))).thenReturn(2);
        when(repository.countExpired(NOW)).thenReturn(0L);

        scheduler.cleanup();

        verify(repository, times(2)).findExpiredIds(NOW, 500);
        verify(repository).deleteByIds(List.of(1L, 2L));
    }

    @Test
    @DisplayName("max-batches-per-run 限制单次删除批数")
    void maxBatches() {
        properties.getCleanup().setMaxBatchesPerRun(2);
        when(repository.findExpiredIds(NOW, 500)).thenReturn(List.of(1L));
        when(repository.deleteByIds(List.of(1L))).thenReturn(1);
        when(repository.countExpired(NOW)).thenReturn(100L);

        scheduler.cleanup();

        verify(repository, times(2)).deleteByIds(List.of(1L));
    }

    @Test
    @DisplayName("清理关闭：完全跳过")
    void disabled() {
        properties.getCleanup().setEnabled(false);
        scheduler.cleanup();
        verify(repository, never()).findExpiredIds(any(), eq(500));
    }

}
