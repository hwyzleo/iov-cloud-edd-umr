package net.hwyz.iov.cloud.edd.umr.service.infrastructure.gateway;

import cn.hutool.core.codec.Base64;
import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import cn.hutool.http.HttpUtil;
import cn.hutool.json.JSONUtil;
import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.edd.umr.service.domain.gateway.ExMpPushService;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.MessageVo;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.NotificationVo;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.PushDeliveryResult;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * 外部手机推送相关服务极光 SP 实现类。
 * <p>
 * 逐设备投递并分类结果；不记录 pushToken 与请求体。
 *
 * @author hwyz_leo
 */
@Slf4j
@Service
public class JiguangMpPushServiceImpl implements ExMpPushService {

    /**
     * 接口调用地址
     */
    private static final String URL = "https://api.jpush.cn/v3/push";

    /**
     * App Key
     */
    private final String appKey;
    /**
     * Master Secret
     */
    private final String masterSecret;
    /**
     * 连接超时
     */
    private final Duration connectTimeout;
    /**
     * 读取超时
     */
    private final Duration readTimeout;
    /**
     * 是否使用生产 APNs 环境
     */
    private final boolean apnsProduction;

    public JiguangMpPushServiceImpl(@Value("${sp.jpush.app-key:}") String appKey,
                                    @Value("${sp.jpush.master-secret:}") String masterSecret,
                                    @Value("${sp.jpush.connect-timeout:2s}") Duration connectTimeout,
                                    @Value("${sp.jpush.read-timeout:5s}") Duration readTimeout,
                                    @Value("${sp.jpush.apns-production:true}") boolean apnsProduction) {
        this.appKey = appKey;
        this.masterSecret = masterSecret;
        this.connectTimeout = connectTimeout;
        this.readTimeout = readTimeout;
        this.apnsProduction = apnsProduction;
    }

    @Override
    public PushDeliveryResult push(String pushToken, NotificationVo notification, MessageVo message) {
        try {
            HttpRequest post = HttpUtil.createPost(URL);
            post.setConnectionTimeout((int) connectTimeout.toMillis());
            post.setReadTimeout((int) readTimeout.toMillis());
            post.header("Authorization", buildAuthorization());
            post.body(buildBody(pushToken, notification, message));
            HttpResponse response = post.execute();
            int status = response.getStatus();
            PushDeliveryResult result = JiguangResultClassifier.classify(status, response.body());
            if (result.isSuccess()) {
                log.debug("极光推送受理成功 code={} msgId={}", result.getExternalCode(), result.getExternalMsgId());
            } else {
                log.warn("极光推送未受理 code={} reason={} retryable={}",
                        result.getExternalCode(), result.getFailReason(), result.isRetryable());
            }
            return result;
        } catch (Exception e) {
            log.warn("极光推送调用异常 type={}", e.getClass().getSimpleName());
            return JiguangResultClassifier.ioError();
        }
    }

    /**
     * 构建 Authorization。
     *
     * @return Authorization
     */
    private String buildAuthorization() {
        return "Basic " + Base64.encode(appKey + ":" + masterSecret);
    }

    /**
     * 构建请求体（单设备 registration_id）。
     *
     * @param pushToken    推送 token
     * @param notification 通知
     * @param message      自定义消息
     * @return 请求体 JSON
     */
    private String buildBody(String pushToken, NotificationVo notification, MessageVo message) {
        Map<String, Object> body = new HashMap<>();
        body.put("platform", "all");
        body.put("audience", Map.of("registration_id", Set.of(pushToken)));
        body.put("options", Map.of("apns_production", apnsProduction));
        if (notification != null) {
            body.put("notification", notification);
        }
        if (message != null) {
            body.put("message", message);
        }
        return JSONUtil.toJsonStr(body);
    }

}
