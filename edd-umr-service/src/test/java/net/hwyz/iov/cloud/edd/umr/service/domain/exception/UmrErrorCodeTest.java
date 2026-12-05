package net.hwyz.iov.cloud.edd.umr.service.domain.exception;

import net.hwyz.iov.cloud.framework.common.exception.ErrorCode;
import net.hwyz.iov.cloud.framework.common.exception.HttpStatusAware;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

/**
 * EDD-UMR 错误码契约测试：鉴权边界在 SGW + CIAM，本服务不得用 401 表达身份问题。
 *
 * @author hwyz_leo
 */
class UmrErrorCodeTest {

    @Test
    @DisplayName("UMR 错误码不声明 401（身份问题不得伪装成未登录）")
    void noUnauthorizedStatus() {
        Arrays.stream(UmrErrorCode.values()).forEach(code ->
                assertNotEquals(401, ((HttpStatusAware) code).getHttpStatus(), code.name()));
    }

    @Test
    @DisplayName("参数错误复用框架通用码且保持 400")
    void invalidParamUsesCommonCode() {
        assertEquals("100001", UmrErrorCode.INVALID_PARAM.getCode());
        assertEquals(400, UmrErrorCode.INVALID_PARAM.getHttpStatus());
    }

    @Test
    @DisplayName("可信身份缺失为系统异常，不走业务异常出口")
    void identityMissingIsSystemError() {
        MobileIdentityUnavailableException exception = new MobileIdentityUnavailableException("缺少可信身份头 X-User-Id");
        assertEquals(false, exception instanceof ErrorCode);
        assertEquals("缺少可信身份头 X-User-Id", exception.getMessage());
    }

}
