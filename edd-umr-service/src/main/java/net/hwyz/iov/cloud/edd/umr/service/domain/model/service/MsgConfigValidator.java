package net.hwyz.iov.cloud.edd.umr.service.domain.model.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import net.hwyz.iov.cloud.edd.umr.service.domain.exception.UmrErrorCode;
import net.hwyz.iov.cloud.framework.common.exception.BusinessException;
import org.springframework.stereotype.Component;

import java.util.Iterator;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * msg_config 结构校验器。
 * <p>
 * 根字段仅允许 isNotification/isMessage/extras；两个开关至少一个为 true；
 * extras 最多 32 键且值仅允许标量。校验失败不得执行 INSERT/UPDATE。
 *
 * @author hwyz_leo
 */
@Component
@RequiredArgsConstructor
public class MsgConfigValidator {

    private static final Set<String> ALLOWED_ROOT_FIELDS = Set.of("isNotification", "isMessage", "extras");
    private static final Pattern EXTRAS_KEY = Pattern.compile("^[A-Za-z][A-Za-z0-9_.-]{0,63}$");
    private static final int MAX_EXTRAS_KEYS = 32;

    private final ObjectMapper objectMapper;

    /**
     * 校验 msg_config 并返回规范化 JSON。
     *
     * @param msgConfig  原始 JSON 字符串
     * @param msgTitle   消息标题
     * @param msgContent 消息内容
     * @return 规范化 JSON 字符串
     * @throws BusinessException 校验失败
     */
    public String validate(String msgConfig, String msgTitle, String msgContent) {
        if (msgConfig == null || msgConfig.isBlank()) {
            throw invalid("msgConfig 不能为空");
        }
        JsonNode root;
        try {
            root = objectMapper.readTree(msgConfig);
        } catch (Exception e) {
            throw invalid("msgConfig 必须是合法 JSON Object");
        }
        if (root == null || !root.isObject()) {
            throw invalid("msgConfig 必须是 JSON Object");
        }
        Iterator<String> names = root.fieldNames();
        while (names.hasNext()) {
            String field = names.next();
            if (!ALLOWED_ROOT_FIELDS.contains(field)) {
                throw invalid("msgConfig 存在未知字段: " + field);
            }
        }
        Boolean isNotification = readBoolean(root, "isNotification");
        Boolean isMessage = readBoolean(root, "isMessage");
        if (!Boolean.TRUE.equals(isNotification) && !Boolean.TRUE.equals(isMessage)) {
            throw invalid("msgConfig 中 isNotification/isMessage 至少一个为 true");
        }
        if (Boolean.TRUE.equals(isNotification) && isBlank(msgTitle)) {
            throw invalid("isNotification=true 时 msgTitle 必填");
        }
        if (Boolean.TRUE.equals(isMessage) && (isBlank(msgTitle) || isBlank(msgContent))) {
            throw invalid("isMessage=true 时 msgTitle、msgContent 必填");
        }
        validateExtras(root.get("extras"));
        return root.toString();
    }

    private Boolean readBoolean(JsonNode root, String field) {
        JsonNode node = root.get(field);
        if (node == null) {
            return null;
        }
        if (!node.isBoolean()) {
            throw invalid("msgConfig." + field + " 必须为 Boolean");
        }
        return node.booleanValue();
    }

    private void validateExtras(JsonNode extras) {
        if (extras == null || extras.isNull()) {
            return;
        }
        if (!extras.isObject()) {
            throw invalid("msgConfig.extras 必须为 Object");
        }
        if (extras.size() > MAX_EXTRAS_KEYS) {
            throw invalid("msgConfig.extras 键数量不能超过 " + MAX_EXTRAS_KEYS);
        }
        Iterator<String> keys = extras.fieldNames();
        while (keys.hasNext()) {
            String key = keys.next();
            if (!EXTRAS_KEY.matcher(key).matches()) {
                throw invalid("msgConfig.extras 键名非法: " + key);
            }
            JsonNode value = extras.get(key);
            if (value != null && !value.isValueNode()) {
                throw invalid("msgConfig.extras 值仅允许 string/number/boolean/null: " + key);
            }
        }
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private static BusinessException invalid(String detail) {
        return new BusinessException(UmrErrorCode.INVALID_PARAM, detail);
    }

}
