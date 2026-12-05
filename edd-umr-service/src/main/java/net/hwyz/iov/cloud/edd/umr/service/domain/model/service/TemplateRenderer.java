package net.hwyz.iov.cloud.edd.umr.service.domain.model.service;

import net.hwyz.iov.cloud.edd.umr.service.domain.exception.UmrErrorCode;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.TemplateRenderResult;
import net.hwyz.iov.cloud.framework.common.exception.BusinessException;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * MC 模板渲染器：仅支持 {{key}} 白名单变量替换，不引入模板引擎。
 *
 * @author hwyz_leo
 */
@Component
public class TemplateRenderer {

    /** 变量键规则（与模板 msg_config.params 声明一致） **/
    public static final Pattern VAR_KEY = Pattern.compile("^[A-Za-z][A-Za-z0-9_]{0,31}$");
    /** {{key}} 占位符 **/
    private static final Pattern PLACEHOLDER = Pattern.compile("\\{\\{\\s*([A-Za-z][A-Za-z0-9_]{0,31})\\s*}}");
    /** 标题上限（tb_message.title） **/
    public static final int MAX_TITLE_LENGTH = 128;
    /** 正文上限（tb_message.content） **/
    public static final int MAX_CONTENT_LENGTH = 2000;

    /**
     * 提取文本中的变量键（去重保序）。
     *
     * @param text 文本
     * @return 变量键集合
     */
    public Set<String> extractVariables(String text) {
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

    /**
     * 校验模板正文变量全部已声明（模板保存时使用）。
     *
     * @param title    标题
     * @param content  正文
     * @param declared 已声明变量键
     * @throws BusinessException 存在未声明变量
     */
    public void validateContent(String title, String content, Collection<String> declared) {
        Set<String> used = new LinkedHashSet<>();
        used.addAll(extractVariables(title));
        used.addAll(extractVariables(content));
        for (String key : used) {
            if (declared == null || !declared.contains(key)) {
                throw invalid("模板变量未在 params 中声明: " + key);
            }
        }
    }

    /**
     * 校验参数集合：键 ⊆ 声明键、声明键全覆盖、值仅 string/number/boolean。
     *
     * @param params   参数
     * @param declared 声明键
     * @throws BusinessException 校验失败
     */
    public void validateParams(Map<String, Object> params, Collection<String> declared) {
        Map<String, Object> values = params == null ? Map.of() : params;
        for (String key : values.keySet()) {
            if (declared == null || !declared.contains(key)) {
                throw invalid("params 含未声明键: " + key);
            }
            Object value = values.get(key);
            if (value != null && !isScalar(value)) {
                throw invalid("params 值仅允许 string/number/boolean: " + key);
            }
        }
        if (declared != null) {
            for (String key : declared) {
                if (!values.containsKey(key) || values.get(key) == null) {
                    throw invalid("params 缺少模板必需变量: " + key);
                }
            }
        }
    }

    /**
     * 渲染模板。
     *
     * @param title    标题模板
     * @param content  正文模板
     * @param params   参数
     * @param declared 声明键
     * @return 渲染结果（校验渲染后长度）
     * @throws BusinessException 校验失败
     */
    public TemplateRenderResult render(String title, String content, Map<String, Object> params,
                                       Collection<String> declared) {
        validateParams(params, declared);
        Map<String, Object> values = params == null ? Map.of() : params;
        String renderedTitle = replace(title, values);
        String renderedContent = replace(content, values);
        if (renderedTitle == null || renderedTitle.isBlank()) {
            throw invalid("消息标题不能为空");
        }
        if (renderedTitle.length() > MAX_TITLE_LENGTH) {
            throw invalid("渲染后标题长度不能超过 " + MAX_TITLE_LENGTH);
        }
        if (renderedContent == null || renderedContent.isBlank()) {
            throw invalid("消息正文不能为空");
        }
        if (renderedContent.length() > MAX_CONTENT_LENGTH) {
            throw invalid("渲染后正文长度不能超过 " + MAX_CONTENT_LENGTH);
        }
        return TemplateRenderResult.builder().title(renderedTitle).content(renderedContent).build();
    }

    private String replace(String template, Map<String, Object> values) {
        if (template == null) {
            return null;
        }
        Matcher matcher = PLACEHOLDER.matcher(template);
        StringBuilder builder = new StringBuilder();
        while (matcher.find()) {
            String key = matcher.group(1);
            Object value = values.get(key);
            if (value == null) {
                throw invalid("模板变量缺少取值: " + key);
            }
            matcher.appendReplacement(builder, Matcher.quoteReplacement(String.valueOf(value)));
        }
        matcher.appendTail(builder);
        return builder.toString();
    }

    private boolean isScalar(Object value) {
        return value instanceof CharSequence || value instanceof Number || value instanceof Boolean;
    }

    private static BusinessException invalid(String detail) {
        return new BusinessException(UmrErrorCode.INVALID_PARAM, detail);
    }

}
