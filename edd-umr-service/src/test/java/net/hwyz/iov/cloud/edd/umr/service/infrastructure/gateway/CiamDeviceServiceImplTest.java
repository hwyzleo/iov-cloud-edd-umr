package net.hwyz.iov.cloud.edd.umr.service.infrastructure.gateway;

import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.PushTarget;
import net.hwyz.iov.cloud.sec.ciam.api.service.CiamDeviceService;
import net.hwyz.iov.cloud.sec.ciam.api.vo.PushTargetInvalidateRequest;
import net.hwyz.iov.cloud.sec.ciam.api.vo.PushTargetVo;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CiamDeviceServiceImplTest {

    @Mock
    private CiamDeviceService ciamDeviceService;

    @Test
    @DisplayName("CIAM 返回 null 防御为空列表，字段完整映射")
    void getPushTargets() {
        CiamDeviceServiceImpl service = new CiamDeviceServiceImpl(ciamDeviceService);
        when(ciamDeviceService.getPushTargets("1000001")).thenReturn(null);
        assertTrue(service.getPushTargets("1000001").isEmpty());

        when(ciamDeviceService.getPushTargets("1000001")).thenReturn(List.of(
                PushTargetVo.builder().deviceId("d1").clientType("MOBILE").pushToken("t1")
                        .channel("JPUSH").build()));
        List<PushTarget> targets = service.getPushTargets("1000001");
        assertEquals(1, targets.size());
        assertEquals("d1", targets.get(0).getDeviceId());
        assertEquals("MOBILE", targets.get(0).getClientType());
        assertEquals("t1", targets.get(0).getPushToken());
        assertEquals("JPUSH", targets.get(0).getChannel());
    }

    @Test
    @DisplayName("失效回写使用 deviceId + 原 token + 稳定 reason")
    void invalidate() {
        CiamDeviceServiceImpl service = new CiamDeviceServiceImpl(ciamDeviceService);
        service.invalidatePushTarget("d1", "t1", "PUSH_TOKEN_INVALID");
        ArgumentCaptor<PushTargetInvalidateRequest> captor =
                ArgumentCaptor.forClass(PushTargetInvalidateRequest.class);
        verify(ciamDeviceService).invalidatePushTarget(captor.capture());
        assertEquals("d1", captor.getValue().getDeviceId());
        assertEquals("t1", captor.getValue().getPushToken());
        assertEquals("PUSH_TOKEN_INVALID", captor.getValue().getReason());
    }

}
