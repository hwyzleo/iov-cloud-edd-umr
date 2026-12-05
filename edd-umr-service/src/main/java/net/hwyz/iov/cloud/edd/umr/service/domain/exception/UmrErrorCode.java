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
 * <p>
 * 不定义 401：鉴权边界在 SGW + CIAM，本服务可信身份缺失属网关透传故障，
 * 由 {@link MobileIdentityUnavailableException} 走系统异常路径返回 HTTP 500。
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
    };

    private final String code;
    private final String message;

}
