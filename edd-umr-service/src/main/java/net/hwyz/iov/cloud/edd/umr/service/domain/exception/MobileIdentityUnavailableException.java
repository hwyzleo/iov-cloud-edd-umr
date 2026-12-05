package net.hwyz.iov.cloud.edd.umr.service.domain.exception;

/**
 * 可信身份缺失异常（系统异常，非业务异常）。
 * <p>
 * 鉴权边界在 SGW + CIAM：SGW 校验通过后向被调服务注入平台标准身份头 {@code X-User-Id}，
 * 框架 {@code HeaderInterceptor} 已将其写入安全上下文。UMR 只消费该上下文，不再自造身份头。
 * 上下文缺失说明网关路由/透传配置故障（属服务端内部错误），
 * 由框架统一异常出口返回 HTTP 500 + 通用内部错误码，严禁以 401 伪装成「用户未登录」。
 *
 * @author hwyz_leo
 */
public class MobileIdentityUnavailableException extends RuntimeException {

    public MobileIdentityUnavailableException(String message) {
        super(message);
    }

}
