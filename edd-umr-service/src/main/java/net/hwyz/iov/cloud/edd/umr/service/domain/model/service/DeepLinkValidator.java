package net.hwyz.iov.cloud.edd.umr.service.domain.model.service;

import lombok.RequiredArgsConstructor;
import net.hwyz.iov.cloud.edd.umr.service.domain.exception.UmrErrorCode;
import net.hwyz.iov.cloud.edd.umr.service.infrastructure.config.MessageProperties;
import net.hwyz.iov.cloud.framework.common.exception.BusinessException;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * deepLink 白名单校验：仅允许配置的 scheme 前缀。
 *
 * @author hwyz_leo
 */
@Component
@RequiredArgsConstructor
public class DeepLinkValidator {

    /** deepLink 上限（tb_message.deep_link） **/
    private static final int MAX_LENGTH = 512;

    private final MessageProperties messageProperties;

    /**
     * 校验 deepLink。
     *
     * @param deepLink 跳转链接（可空）
     * @throws BusinessException 非白名单前缀、含空白或超长
     */
    public void validate(String deepLink) {
        if (deepLink == null || deepLink.isBlank()) {
            return;
        }
        if (deepLink.length() > MAX_LENGTH) {
            throw invalid("deepLink 长度不能超过 " + MAX_LENGTH);
        }
        if (deepLink.chars().anyMatch(Character::isWhitespace)) {
            throw invalid("deepLink 不允许包含空白字符");
        }
        for (String prefix : allowedPrefixes()) {
            if (deepLink.startsWith(prefix)) {
                return;
            }
        }
        throw invalid("deepLink 不在白名单前缀内: " + deepLink);
    }

    private List<String> allowedPrefixes() {
        List<String> prefixes = new ArrayList<>();
        List<String> configured = messageProperties.getDeeplink().getAllowedSchemes();
        if (configured == null) {
            return prefixes;
        }
        for (String scheme : configured) {
            if (scheme == null || scheme.isBlank()) {
                continue;
            }
            String normalized = scheme.trim();
            if (!normalized.endsWith("://")) {
                normalized = normalized.endsWith(":") ? normalized + "//" : normalized + "://";
            }
            prefixes.add(normalized);
        }
        return prefixes;
    }

    private static BusinessException invalid(String detail) {
        return new BusinessException(UmrErrorCode.INVALID_PARAM, detail);
    }

}
