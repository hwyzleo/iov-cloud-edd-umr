package net.hwyz.iov.cloud.edd.umr.service.adapter.web.util;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.edd.umr.service.adapter.web.filter.MobileAccountHeaderFilter;
import net.hwyz.iov.cloud.edd.umr.service.domain.exception.UmrErrorCode;
import net.hwyz.iov.cloud.edd.umr.service.infrastructure.config.MessageProperties;
import net.hwyz.iov.cloud.framework.common.exception.BusinessException;
import org.springframework.stereotype.Component;

/**
 * APP 账号解析：仅信任 SGW 透传头（默认 X-Account-Id），缺失由 {@link MobileAccountHeaderFilter} 拦截为 401。
 *
 * @author hwyz_leo
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MobileAccountResolver {

    /** 账号标识长度上限 **/
    private static final int MAX_ACCOUNT_LENGTH = 64;

    private final MessageProperties messageProperties;

    /**
     * 解析并校验账号标识。
     *
     * @param request HTTP 请求
     * @return 账号标识
     * @throws BusinessException 缺少透传头或长度非法
     */
    public String require(HttpServletRequest request) {
        String headerName = messageProperties.getMobile().getAuthHeader();
        Object resolved = request == null ? null : request.getAttribute(MobileAccountHeaderFilter.ATTR_ACCOUNT_ID);
        String accountId = resolved instanceof String value ? value
                : (request == null ? null : request.getHeader(headerName));
        if (accountId == null || accountId.isBlank()) {
            log.warn("MOBILE_AUTH_HEADER_MISSING header={}", headerName);
            throw new BusinessException(UmrErrorCode.MOBILE_AUTH_HEADER_MISSING, "缺少移动端鉴权头");
        }
        String trimmed = accountId.trim();
        if (trimmed.length() > MAX_ACCOUNT_LENGTH) {
            throw new BusinessException(UmrErrorCode.INVALID_PARAM, "accountId 长度不能超过 " + MAX_ACCOUNT_LENGTH);
        }
        return trimmed;
    }

}
