package net.hwyz.iov.cloud.edd.umr.service.infrastructure.gateway;

import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.PushDeliveryResult;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.PushFailReasons;

import java.util.Set;

/**
 * 极光推送响应分类。
 * <p>
 * 分类口径（EDD-UMR-DSN-CR-002 §4.6）：
 * <ul>
 *   <li>HTTP 200 且无 error：当前设备成功；</li>
 *   <li>HTTP 200 且含 error.code：不可重试失败，其中明确 token 无效/未注册标记 invalidToken；</li>
 *   <li>HTTP 400/401/403/404：不可重试失败；</li>
 *   <li>HTTP 429/5xx/IOException/超时：可重试失败。</li>
 * </ul>
 *
 * @author hwyz_leo
 */
public final class JiguangResultClassifier {

    /** 极光明确表示 audience（registration_id）无法匹配/未注册的错误码 **/
    private static final Set<String> INVALID_TOKEN_CODES = Set.of("1011");

    private JiguangResultClassifier() {
    }

    /**
     * 分类 HTTP 响应。
     *
     * @param status HTTP 状态码
     * @param body   响应体
     * @return 单设备分类结果
     */
    public static PushDeliveryResult classify(int status, String body) {
        if (status == 200) {
            if (body == null || body.isBlank()) {
                return PushDeliveryResult.success("200", null);
            }
            JSONObject json;
            try {
                json = JSONUtil.parseObj(body);
            } catch (Exception e) {
                return PushDeliveryResult.nonRetryable("200", PushFailReasons.CHANNEL_ERROR);
            }
            JSONObject error = json.getJSONObject("error");
            if (error != null) {
                String code = error.getStr("code");
                String externalCode = code == null ? "200" : code;
                if (code != null && INVALID_TOKEN_CODES.contains(code)) {
                    return PushDeliveryResult.invalidToken(externalCode);
                }
                return PushDeliveryResult.nonRetryable(externalCode, PushFailReasons.CHANNEL_REJECTED);
            }
            String msgId = json.getStr("msg_id");
            return PushDeliveryResult.success("200", msgId);
        }
        if (status == 408 || status == 429 || status >= 500) {
            return PushDeliveryResult.retryable(String.valueOf(status), PushFailReasons.CHANNEL_ERROR);
        }
        if (status >= 400) {
            return PushDeliveryResult.nonRetryable(String.valueOf(status), PushFailReasons.CHANNEL_REJECTED);
        }
        return PushDeliveryResult.nonRetryable(String.valueOf(status), PushFailReasons.CHANNEL_ERROR);
    }

    /**
     * IO/超时分类。
     *
     * @return 可重试失败
     */
    public static PushDeliveryResult ioError() {
        return PushDeliveryResult.retryable("IO_ERROR", PushFailReasons.CHANNEL_ERROR);
    }

}
