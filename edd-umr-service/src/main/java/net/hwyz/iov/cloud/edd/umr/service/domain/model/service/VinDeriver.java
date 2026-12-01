package net.hwyz.iov.cloud.edd.umr.service.domain.model.service;

import jakarta.annotation.PostConstruct;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;

/**
 * VIN 最小化派生：掩码（前3+后4）与 HMAC-SHA256。
 * <p>
 * 明文仅在内存中使用，不进入仓储、日志或 extras。功能启用且密钥缺失时启动失败。
 *
 * @author hwyz_leo
 */
@Component
public class VinDeriver {

    private static final String HMAC_SHA256 = "HmacSHA256";

    private final boolean pushRecordEnabled;
    private final String vinHmacKey;

    public VinDeriver(@Value("${umr.push-record.enabled:true}") boolean pushRecordEnabled,
                      @Value("${umr.push-record.vin-hmac-key:}") String vinHmacKey) {
        this.pushRecordEnabled = pushRecordEnabled;
        this.vinHmacKey = vinHmacKey;
    }

    /**
     * 启动校验：投递记录功能启用时禁止空密钥或明文降级。
     */
    @PostConstruct
    public void validateKey() {
        if (pushRecordEnabled && (vinHmacKey == null || vinHmacKey.isBlank())) {
            throw new IllegalStateException("umr.push-record.vin-hmac-key 未配置，禁止以空密钥启动");
        }
    }

    /**
     * 派生 VIN 掩码与哈希。
     *
     * @param vin VIN 明文（可空）
     * @return 派生结果；VIN 为空返回 null
     */
    public VinDigest derive(String vin) {
        if (vin == null || vin.isBlank()) {
            return null;
        }
        String value = vin.trim();
        return new VinDigest(mask(value), hmac(value));
    }

    /**
     * VIN 掩码：前 3 位 + 中间 * + 后 4 位；过短时全部掩码，避免暴露完整短值。
     *
     * @param vin VIN 明文
     * @return 掩码
     */
    public static String mask(String vin) {
        if (vin == null || vin.isBlank()) {
            return null;
        }
        String value = vin.trim();
        if (value.length() <= 7) {
            return "*".repeat(value.length());
        }
        // vin_masked 列为 VARCHAR(16)：17 位 VIN 时中间掩码收敛为 9 个 *，仍保留前 3 位 + 后 4 位
        int middle = Math.min(value.length() - 7, 9);
        return value.substring(0, 3) + "*".repeat(middle) + value.substring(value.length() - 4);
    }

    private String hmac(String vin) {
        try {
            Mac mac = Mac.getInstance(HMAC_SHA256);
            mac.init(new SecretKeySpec(vinHmacKey.getBytes(StandardCharsets.UTF_8), HMAC_SHA256));
            return HexFormat.of().formatHex(mac.doFinal(vin.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException("VIN HMAC 计算失败", e);
        }
    }

    /**
     * VIN 派生结果。
     */
    @Getter
    @RequiredArgsConstructor
    public static class VinDigest {
        /** 掩码 **/
        private final String masked;
        /** HMAC-SHA256 十六进制 **/
        private final String hash;
    }

}
