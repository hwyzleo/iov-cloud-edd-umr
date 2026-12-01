package net.hwyz.iov.cloud.edd.umr.service.infrastructure.ratelimit;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * 测试推送多实例一致限流：操作员 + 模板 10 秒一次。
 * <p>
 * Redis 不可用时 fail-closed，避免绕过限流；不记录 pushToken。
 *
 * @author hwyz_leo
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TestPushRateLimiter {

    private static final String KEY_PREFIX = "umr:template:test-push:";
    private static final Duration WINDOW = Duration.ofSeconds(10);

    private final StringRedisTemplate stringRedisTemplate;

    /**
     * 尝试获取限流窗口。
     *
     * @param operator     操作员
     * @param templateCode 模板代码
     * @return true 表示允许本次测试推送
     */
    public boolean tryAcquire(String operator, String templateCode) {
        String user = operator == null || operator.isBlank() ? "unknown" : operator;
        String key = KEY_PREFIX + user + ":" + templateCode;
        try {
            return Boolean.TRUE.equals(stringRedisTemplate.opsForValue().setIfAbsent(key, "1", WINDOW));
        } catch (Exception e) {
            log.warn("测试推送限流服务不可用，按拒绝处理 type={}", e.getClass().getSimpleName());
            return false;
        }
    }

}
