package net.hwyz.iov.cloud.edd.umr.service.infrastructure.gateway;

import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.MessageVo;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.NotificationVo;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.time.Duration;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 极光推送请求体构建单元测试（不发起真实 HTTP）。
 *
 * @author hwyz_leo
 */
class JiguangMpPushServiceImplTest {

    @Test
    @DisplayName("apns_production=true：请求体包含 options.apns_production=true 且保留既有字段")
    void buildBodyWithProductionApns() throws Exception {
        JiguangMpPushServiceImpl service = newService(true);

        JSONObject body = JSONUtil.parseObj(invokeBuildBody(service));

        assertTrue(body.getJSONObject("options").getBool("apns_production"));
        assertEquals("all", body.getStr("platform"));
        assertEquals("token-1", body.getJSONObject("audience")
                .getJSONArray("registration_id").getStr(0));
        assertEquals("通知标题", body.getJSONObject("notification").getStr("alert"));
        assertEquals("消息标题", body.getJSONObject("message").getStr("title"));
        assertFalse(body.toString().contains("master-secret"));
    }

    @Test
    @DisplayName("apns_production=false：请求体包含 options.apns_production=false")
    void buildBodyWithSandboxApns() throws Exception {
        JiguangMpPushServiceImpl service = newService(false);

        JSONObject body = JSONUtil.parseObj(invokeBuildBody(service));

        assertFalse(body.getJSONObject("options").getBool("apns_production"));
        assertEquals("all", body.getStr("platform"));
    }

    @Test
    @DisplayName("配置默认值为 true")
    void apnsProductionDefaultsToTrue() throws Exception {
        Constructor<?> constructor = JiguangMpPushServiceImpl.class.getDeclaredConstructors()[0];
        Value value = constructor.getParameters()[4].getAnnotation(Value.class);
        assertEquals("${sp.jpush.apns-production:true}", value.value());
    }

    private JiguangMpPushServiceImpl newService(boolean apnsProduction) {
        return new JiguangMpPushServiceImpl("test-app-key", "master-secret",
                Duration.ofSeconds(2), Duration.ofSeconds(5), apnsProduction);
    }

    private String invokeBuildBody(JiguangMpPushServiceImpl service) throws Exception {
        Method method = JiguangMpPushServiceImpl.class.getDeclaredMethod("buildBody",
                String.class, NotificationVo.class, MessageVo.class);
        method.setAccessible(true);
        NotificationVo notification = NotificationVo.builder().alert("通知标题").build();
        MessageVo message = MessageVo.builder()
                .title("消息标题")
                .msgContent("消息内容")
                .extras(Map.of("messageId", "1"))
                .build();
        return (String) method.invoke(service, "token-1", notification, message);
    }

}
