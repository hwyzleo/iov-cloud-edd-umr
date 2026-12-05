package net.hwyz.iov.cloud.edd.umr.service.domain.exception;

import lombok.AllArgsConstructor;
import lombok.Getter;
import net.hwyz.iov.cloud.framework.common.exception.ErrorCode;
import net.hwyz.iov.cloud.framework.common.exception.HttpStatusAware;

/**
 * EDD-UMR 错误码。
 * <p>
 * 按 EDD-UMR-REQ-CR-002 约束不新增专属号段，复用框架通用参数错误码 {@code 100001}；
 * 机器面（裸 DTO/void 端点）以 HTTP 400 暴露，管理面仍由框架统一返回 HTTP 200 + ApiResponse。
 *
 * @author hwyz_leo
 */
@Getter
@AllArgsConstructor
public enum UmrErrorCode implements ErrorCode, HttpStatusAware {

    /**
     * 参数/业务规则校验失败
     */
    INVALID_PARAM("100001", "参数校验失败") {
        @Override
        public int getHttpStatus() {
            return 400;
        }
    },

    /**
     * 缺少移动端鉴权透传头（复用框架通用参数码，不新增专属数字码段）
     */
    MOBILE_AUTH_HEADER_MISSING("100001", "缺少移动端鉴权头") {
        @Override
        public int getHttpStatus() {
            return 401;
        }
    };

    private final String code;
    private final String message;

}
