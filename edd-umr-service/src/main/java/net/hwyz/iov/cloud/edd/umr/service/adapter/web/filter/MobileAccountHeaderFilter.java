package net.hwyz.iov.cloud.edd.umr.service.adapter.web.filter;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.edd.umr.service.domain.exception.UmrErrorCode;
import net.hwyz.iov.cloud.edd.umr.service.infrastructure.config.MessageProperties;
import net.hwyz.iov.cloud.framework.common.bean.ApiResponse;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * APP 账号透传头校验过滤器（SGW → UMR）。
 * <p>
 * APP 端点为信封面（控制器声明返回 {@link ApiResponse}），框架统一异常出口在该面下业务错误固定
 * HTTP 200 + 业务码；鉴权头缺失必须保持 401 语义（设计 §24.5 / TC-004-11），因此在此处提前拦截。
 * 校验通过后把账号写入请求属性，供 {@code MobileAccountResolver} 读取。
 *
 * @author hwyz_leo
 */
@Slf4j
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 100)
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "umr.message", name = "enabled", havingValue = "true", matchIfMissing = true)
public class MobileAccountHeaderFilter extends OncePerRequestFilter {

    /** APP 消息中心路径前缀 **/
    public static final String MOBILE_MESSAGE_PATH_PREFIX = "/api/mobile/message/v1";

    /** 请求属性：已校验的账号标识 **/
    public static final String ATTR_ACCOUNT_ID = "umr.accountId";

    /** 账号标识长度上限 **/
    private static final int MAX_ACCOUNT_LENGTH = 64;

    private final MessageProperties messageProperties;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        return path == null || !path.startsWith(MOBILE_MESSAGE_PATH_PREFIX);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String headerName = messageProperties.getMobile().getAuthHeader();
        String accountId = request.getHeader(headerName);
        if (accountId == null || accountId.isBlank()) {
            log.warn("MOBILE_AUTH_HEADER_MISSING header={} uri={}", headerName, request.getRequestURI());
            writeFailure(response, HttpServletResponse.SC_UNAUTHORIZED, UmrErrorCode.MOBILE_AUTH_HEADER_MISSING,
                    "缺少移动端鉴权头");
            return;
        }
        String trimmed = accountId.trim();
        if (trimmed.length() > MAX_ACCOUNT_LENGTH) {
            log.warn("MOBILE_AUTH_HEADER_INVALID header={} length={}", headerName, trimmed.length());
            writeFailure(response, HttpServletResponse.SC_BAD_REQUEST, UmrErrorCode.INVALID_PARAM,
                    "accountId 长度不能超过 " + MAX_ACCOUNT_LENGTH);
            return;
        }
        request.setAttribute(ATTR_ACCOUNT_ID, trimmed);
        filterChain.doFilter(request, response);
    }

    private void writeFailure(HttpServletResponse response, int status, UmrErrorCode errorCode, String detail)
            throws IOException {
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        objectMapper.writeValue(response.getWriter(), ApiResponse.fail(errorCode, detail));
    }

}
