package net.hwyz.iov.cloud.edd.umr.service.adapter.web.util;

import net.hwyz.iov.cloud.framework.security.util.SecurityUtils;

/**
 * MPT 操作员标识工具。
 *
 * @author hwyz_leo
 */
public final class OperatorUtil {

    private OperatorUtil() {
    }

    /**
     * 获取当前操作员标识（用户ID优先，其次用户名）。
     *
     * @return 操作员标识
     */
    public static String currentOperator() {
        try {
            Long userId = SecurityUtils.getUserId();
            if (userId != null) {
                return String.valueOf(userId);
            }
            String username = SecurityUtils.getUsername();
            return username == null || username.isBlank() ? "unknown" : username;
        } catch (Exception e) {
            return "unknown";
        }
    }

}
