package net.hwyz.iov.cloud.edd.umr.service.domain.model.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.PushEventState;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.PushOccurredAt;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;

/**
 * 受控 extras 生成与摘要。
 * <p>
 * 新入口 extras 固定为 operationId/capability/action/state/occurredAt，
 * capability/action 当前固定 UNKNOWN；不读取调用方或模板 extras。
 *
 * @author hwyz_leo
 */
@Component
public class ControlledExtrasFactory {

    /** 固定能力占位 **/
    public static final String UNKNOWN = "UNKNOWN";

    private final ObjectMapper objectMapper;
    private final boolean extrasEnabled;

    public ControlledExtrasFactory(ObjectMapper objectMapper,
                                   @Value("${umr.push-record.extras.enabled:true}") boolean extrasEnabled) {
        this.objectMapper = objectMapper;
        this.extrasEnabled = extrasEnabled;
    }

    /**
     * 构建新入口受控 extras。
     *
     * @param operationId 业务操作ID
     * @param state       终态
     * @param occurredAt  业务发生时间
     * @return 受控 extras；关闭时返回 null
     */
    public Map<String, Object> build(String operationId, PushEventState state, PushOccurredAt occurredAt) {
        if (!extrasEnabled) {
            return null;
        }
        Map<String, Object> extras = new LinkedHashMap<>();
        extras.put("operationId", operationId);
        extras.put("capability", UNKNOWN);
        extras.put("action", UNKNOWN);
        extras.put("state", state.name());
        extras.put("occurredAt", occurredAt.format());
        return extras;
    }

    /**
     * 构建消息中心提醒 extras（固定且仅含 messageId/categoryCode）。
     * <p>
     * 仅用于 {@code MESSAGE_CENTER_NOTIFY} 事件，不改动远程操作结果的 5 键集合。
     *
     * @param messageId    消息主体 id
     * @param categoryCode 分类代码
     * @return 受控 extras；关闭时返回 null
     */
    public Map<String, Object> buildMessageCenter(Long messageId, String categoryCode) {
        if (!extrasEnabled) {
            return null;
        }
        Map<String, Object> extras = new LinkedHashMap<>();
        extras.put("messageId", messageId == null ? null : String.valueOf(messageId));
        extras.put("categoryCode", categoryCode);
        return extras;
    }

    /**
     * 键排序后的规范化 JSON 的 SHA-256；空值返回 null。
     *
     * @param extras extras
     * @return 十六进制摘要
     */
    public String digest(Map<String, Object> extras) {
        if (extras == null || extras.isEmpty()) {
            return null;
        }
        try {
            ObjectMapper canonical = objectMapper.copy()
                    .configure(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS, true);
            String json = canonical.writeValueAsString(new TreeMap<>(extras));
            MessageDigest sha256 = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(sha256.digest(json.getBytes(StandardCharsets.UTF_8)));
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("extras 规范化失败", e);
        } catch (Exception e) {
            throw new IllegalStateException("extras 摘要计算失败", e);
        }
    }

    /**
     * 键名（排序后逗号分隔，不含值）；空值返回 null。
     *
     * @param extras extras
     * @return 键名
     */
    public String keys(Map<String, Object> extras) {
        if (extras == null || extras.isEmpty()) {
            return null;
        }
        return String.join(",", new TreeMap<>(extras).keySet());
    }

}
