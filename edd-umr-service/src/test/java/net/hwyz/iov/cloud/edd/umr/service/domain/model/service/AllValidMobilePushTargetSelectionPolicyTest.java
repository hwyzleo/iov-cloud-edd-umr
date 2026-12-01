package net.hwyz.iov.cloud.edd.umr.service.domain.model.service;

import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.PushTarget;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AllValidMobilePushTargetSelectionPolicyTest {

    private final AllValidMobilePushTargetSelectionPolicy policy =
            new AllValidMobilePushTargetSelectionPolicy();

    @Test
    @DisplayName("仅保留 MOBILE 且 deviceId/token 非空")
    void select() {
        List<PushTarget> targets = List.of(
                PushTarget.builder().deviceId("d1").clientType("MOBILE").pushToken("t1").channel("JPUSH").build(),
                PushTarget.builder().deviceId("d2").clientType("MOBILE").pushToken(" ").channel("JPUSH").build(),
                PushTarget.builder().deviceId(" ").clientType("MOBILE").pushToken("t3").channel("JPUSH").build(),
                PushTarget.builder().deviceId("d4").clientType("TBOX").pushToken("t4").channel("JPUSH").build(),
                PushTarget.builder().deviceId("d5").clientType("MOBILE").pushToken("t5").channel("APNS").build());
        List<PushTarget> selected = policy.select(targets);
        assertEquals(2, selected.size());
        assertEquals("d1", selected.get(0).getDeviceId());
        assertEquals("d5", selected.get(1).getDeviceId());
    }

    @Test
    @DisplayName("null/空列表不抛 NPE")
    void nullSafe() {
        assertTrue(policy.select(null).isEmpty());
        assertTrue(policy.select(List.of()).isEmpty());
    }

}
