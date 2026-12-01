package net.hwyz.iov.cloud.edd.umr.service.domain.model.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class VinDeriverTest {

    @Test
    @DisplayName("掩码：前3+中间*+后4")
    void mask() {
        assertEquals("LSV*********0001", VinDeriver.mask("LSVAM4185E2170001"));
        assertEquals("******", VinDeriver.mask("ABC123"));
        assertNull(VinDeriver.mask(null));
    }

    @Test
    @DisplayName("HMAC-SHA256 稳定 64 位十六进制")
    void hmac() {
        VinDeriver deriver = new VinDeriver(true, "unit-test-key");
        VinDeriver.VinDigest first = deriver.derive("LSVAM4185E2170001");
        VinDeriver.VinDigest second = deriver.derive("LSVAM4185E2170001");
        assertEquals(64, first.getHash().length());
        assertEquals(first.getHash(), second.getHash());
        assertNull(deriver.derive(" "));
    }

    @Test
    @DisplayName("功能启用且密钥缺失：启动校验失败")
    void missingKeyFailsFast() {
        VinDeriver deriver = new VinDeriver(true, "");
        assertThrows(IllegalStateException.class, deriver::validateKey);
        new VinDeriver(false, "").validateKey();
    }

}
