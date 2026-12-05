package net.hwyz.iov.cloud.edd.umr.service.adapter.web.util;

import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.edd.umr.service.domain.exception.MobileIdentityUnavailableException;
import net.hwyz.iov.cloud.edd.umr.service.domain.exception.UmrErrorCode;
import net.hwyz.iov.cloud.framework.common.constant.CustomHeaders;
import net.hwyz.iov.cloud.framework.common.exception.BusinessException;
import net.hwyz.iov.cloud.framework.web.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/**
 * APP 账号解析：鉴权在 SGW + CIAM，UMR 只消费框架安全上下文中的可信用户标识。
 * <p>
 * {@code framework-security-starter} 已注册 {@code HeaderInterceptor}，把 SGW 注入的平台标准身份头
 * {@code X-User-Id} 写入 {@link SecurityContextHolder}；本服务不再自定义身份头、不再自判 401。
 * <p>
 * 上下文里取不到标识时按「网关路由/透传配置故障」处理：抛系统异常，由框架统一异常出口返回
 * HTTP 500 + 通用内部错误码（{@code MobileIdentityUnavailableException} 不继承 {@code BusinessException}）。
 *
 * @author hwyz_leo
 */
@Slf4j
@Component
public class MobileAccountResolver {

    /** 账号标识长度上限 **/
    private static final int MAX_ACCOUNT_LENGTH = 64;

    /**
     * 从安全上下文解析并校验账号标识。
     *
     * @return 账号标识（即 SGW 透传的 {@code X-User-Id}）
     * @throws MobileIdentityUnavailableException 缺少可信身份头（系统异常 → 500）
     * @throws BusinessException                  长度非法（参数错误）
     */
    public String require() {
        String userId = SecurityContextHolder.getUserId();
        if (userId == null || userId.isBlank()) {
            log.error("MOBILE_IDENTITY_MISSING header={} source=SecurityContextHolder", CustomHeaders.USER_ID);
            throw new MobileIdentityUnavailableException("缺少可信身份头 " + CustomHeaders.USER_ID);
        }
        String trimmed = userId.trim();
        if (trimmed.length() > MAX_ACCOUNT_LENGTH) {
            throw new BusinessException(UmrErrorCode.INVALID_PARAM, "accountId 长度不能超过 " + MAX_ACCOUNT_LENGTH);
        }
        return trimmed;
    }

}
