package net.hwyz.iov.cloud.edd.umr.service.domain.model.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import net.hwyz.iov.cloud.edd.umr.service.domain.exception.UmrErrorCode;
import net.hwyz.iov.cloud.framework.common.exception.BusinessException;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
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

    /** 消息中心模板类型 **/
    public static final String TYPE_MC = "MC";
    /** 推送模板类型 **/
    public static final String TYPE_MP = "MP";
    /** MC 变量键规则 **/
    private static final Pattern PARAM_KEY = Pattern.compile("^[A-Za-z][A-Za-z0-9_]{0,31}$");
    /** MC 变量声明上限 **/
    private static final int MAX_PARAMS = 32;
    /** {{key}} 占位符 **/
    private static final Pattern PLACEHOLDER = Pattern.compile("\\{\\{\\s*([A-Za-z][A-Za-z0-9_]{0,31})\\s*}}");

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
        JsonNode root = readObject(msgConfig);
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

    /**
     * 按模板类型分派校验。
     *
     * @param type       模板类型（MP/MC）
     * @param msgConfig  原始 JSON 字符串
     * @param msgTitle   消息标题
     * @param msgContent 消息内容
     * @return 规范化 JSON 字符串
     * @throws BusinessException 校验失败
     */
    public String validate(String type, String msgConfig, String msgTitle, String msgContent) {
        if (TYPE_MC.equals(type)) {
            return validateMc(msgConfig, msgTitle, msgContent);
        }
        return validate(msgConfig, msgTitle, msgContent);
    }

    /**
     * 校验 MC 模板：根字段仅 params（string[]），正文 {{key}} 必须 ⊆ params。
     *
     * @param msgConfig  原始 JSON 字符串
     * @param msgTitle   消息标题
     * @param msgContent 消息正文
     * @return 规范化 JSON 字符串
     * @throws BusinessException 校验失败
     */
    public String validateMc(String msgConfig, String msgTitle, String msgContent) {
        if (msgConfig == null || msgConfig.isBlank()) {
            throw invalid("msgConfig 不能为空");
        }
        JsonNode root = readObject(msgConfig);
        Iterator<String> names = root.fieldNames();
        while (names.hasNext()) {
            String field = names.next();
            if (!"params".equals(field)) {
                throw invalid("type=MC 时 msgConfig 仅允许 params 字段: " + field);
            }
        }
        JsonNode params = root.get("params");
        if (params == null || params.isNull()) {
            throw invalid("type=MC 时 msgConfig.params 必填（可为空数组）");
        }
        if (!params.isArray()) {
            throw invalid("msgConfig.params 必须为 string[]");
        }
        Set<String> declared = new LinkedHashSet<>();
        for (JsonNode node : params) {
            if (!node.isTextual()) {
                throw invalid("msgConfig.params 元素必须为字符串");
            }
            String key = node.asText();
            if (!PARAM_KEY.matcher(key).matches()) {
                throw invalid("msgConfig.params 键名非法: " + key);
            }
            if (!declared.add(key)) {
                throw invalid("msgConfig.params 键名重复: " + key);
            }
        }
        if (declared.size() > MAX_PARAMS) {
            throw invalid("msgConfig.params 键数量不能超过 " + MAX_PARAMS);
        }
        if (isBlank(msgTitle)) {
            throw invalid("type=MC 时 msgTitle 必填");
        }
        if (isBlank(msgContent)) {
            throw invalid("type=MC 时 msgContent 必填");
        }
        Set<String> used = new LinkedHashSet<>();
        used.addAll(extractVariables(msgTitle));
        used.addAll(extractVariables(msgContent));
        for (String key : used) {
            if (!declared.contains(key)) {
                throw invalid("模板变量未在 msgConfig.params 中声明: " + key);
            }
        }
        return root.toString();
    }

    /**
     * 读取 MC 模板声明的变量键（解析失败返回空列表）。
     *
     * @param msgConfig 原始 JSON 字符串
     * @return 变量键列表
     */
    public List<String> params(String msgConfig) {
        if (msgConfig == null || msgConfig.isBlank()) {
            return List.of();
        }
        try {
            JsonNode params = readObject(msgConfig).get("params");
            if (params == null || !params.isArray()) {
                return List.of();
            }
            List<String> keys = new ArrayList<>(params.size());
            for (JsonNode node : params) {
                if (node.isTextual()) {
                    keys.add(node.asText());
                }
            }
            return keys;
        } catch (BusinessException e) {
            return List.of();
        }
    }

    private Set<String> extractVariables(String text) {
        Set<String> keys = new LinkedHashSet<>();
        if (text == null || text.isEmpty()) {
            return keys;
        }
        Matcher matcher = PLACEHOLDER.matcher(text);
        while (matcher.find()) {
            keys.add(matcher.group(1));
        }
        return keys;
    }

    private JsonNode readObject(String msgConfig) {
        JsonNode root;
        try {
            root = objectMapper.readTree(msgConfig);
        } catch (Exception e) {
            throw invalid("msgConfig 必须是合法 JSON Object");
        }
        if (root == null || !root.isObject()) {
            throw invalid("msgConfig 必须是 JSON Object");
        }
        return root;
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
