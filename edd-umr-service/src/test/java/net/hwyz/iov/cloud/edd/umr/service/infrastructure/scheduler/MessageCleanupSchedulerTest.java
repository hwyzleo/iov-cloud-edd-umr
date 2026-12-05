package net.hwyz.iov.cloud.edd.umr.service.infrastructure.scheduler;

import net.hwyz.iov.cloud.edd.umr.service.domain.repository.MessageRecipientRepository;
import net.hwyz.iov.cloud.edd.umr.service.domain.repository.MessageRepository;
import net.hwyz.iov.cloud.edd.umr.service.infrastructure.config.MessageProperties;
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
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MessageCleanupSchedulerTest {

    private static final Instant NOW = Instant.parse("2026-12-05T00:00:00Z");

    @Mock
    private MessageRepository messageRepository;
    @Mock
    private MessageRecipientRepository messageRecipientRepository;

    private MessageProperties properties;
    private MessageCleanupScheduler scheduler;

    @BeforeEach
    void setUp() {
        properties = new MessageProperties();
        properties.getCleanup().setBatchSize(500);
        properties.getCleanup().setMaxBatchesPerRun(20);
        properties.getCleanup().setGraceDays(7);
        scheduler = new MessageCleanupScheduler(messageRepository, messageRecipientRepository,
                properties, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    @DisplayName("dry-run：仅计数不删除")
    void dryRun() {
        properties.getCleanup().setDryRun(true);
        when(messageRepository.countExpired(NOW.minusSeconds(7 * 86400))).thenReturn(3L);
        when(messageRecipientRepository.countOrphan()).thenReturn(5L);
        scheduler.cleanup();
        verify(messageRepository, never()).deleteByIds(any());
        verify(messageRecipientRepository, never()).deleteOrphan(anyInt());
    }

    @Test
    @DisplayName("批量删除过期主体后清理孤儿收件箱")
    void batchDelete() {
        Instant cutoff = NOW.minusSeconds(7 * 86400);
        when(messageRepository.findExpiredIds(cutoff, 500))
                .thenReturn(List.of(1L, 2L))
                .thenReturn(List.of());
        when(messageRepository.deleteByIds(List.of(1L, 2L))).thenReturn(2);
        when(messageRecipientRepository.deleteOrphan(500)).thenReturn(4).thenReturn(0);
        scheduler.cleanup();
        verify(messageRepository).deleteByIds(List.of(1L, 2L));
        verify(messageRecipientRepository, org.mockito.Mockito.times(2)).deleteOrphan(500);
    }

    @Test
    @DisplayName("总开关关闭时不执行")
    void disabled() {
        properties.setEnabled(false);
        scheduler.cleanup();
        verifyNoInteractions(messageRepository, messageRecipientRepository);
    }

    @Test
    @DisplayName("清理开关关闭时不执行")
    void cleanupDisabled() {
        properties.getCleanup().setEnabled(false);
        scheduler.cleanup();
        verify(messageRepository, never()).findExpiredIds(any(), eq(500));
    }

}
