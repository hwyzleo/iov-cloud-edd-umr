package net.hwyz.iov.cloud.edd.umr.service.application.service;

import lombok.RequiredArgsConstructor;
import net.hwyz.iov.cloud.edd.umr.service.application.dto.result.MessageComposition;
import net.hwyz.iov.cloud.edd.umr.service.domain.exception.UmrErrorCode;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.MpMsgTemplateDo;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.service.DeepLinkValidator;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.service.MsgConfigValidator;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.service.TemplateRenderer;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.TemplateRenderResult;
import net.hwyz.iov.cloud.edd.umr.service.domain.repository.MpMsgTemplateRepository;
import net.hwyz.iov.cloud.edd.umr.service.domain.repository.MessageCategoryRepository;
import net.hwyz.iov.cloud.edd.umr.service.infrastructure.config.MessageProperties;
import net.hwyz.iov.cloud.framework.common.exception.BusinessException;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

/**
 * 消息内容合成：分类/模板校验、{{key}} 渲染、deepLink 与 bizParams 白名单、推送模板校验。
 *
 * @author hwyz_leo
 */
@Component
@RequiredArgsConstructor
public class MessageContentComposer {

    /** 账号标识长度上限（tb_message_recipient.account_id） **/
    private static final int MAX_ACCOUNT_LENGTH = 64;
    /** 业务键长度上限（tb_message.biz_key / tb_push_record.operation_id 组成部分） **/
    private static final int MAX_BIZ_KEY_LENGTH = 64;

    private final MessageCategoryRepository messageCategoryRepository;
    private final MpMsgTemplateRepository mpMsgTemplateRepository;
    private final MsgConfigValidator msgConfigValidator;
    private final TemplateRenderer templateRenderer;
    private final DeepLinkValidator deepLinkValidator;
    private final MessageProperties messageProperties;

    /**
     * 合成消息：任一校验失败均不落库、不调通道。
     *
     * @param categoryCode     分类代码
     * @param templateCode     MC 模板代码
     * @param params           模板变量
     * @param deepLink         跳转链接
     * @param bizParams        业务跳转参数
     * @param pushEnabled      是否触发推送
     * @param pushTemplateCode 推送模板代码
     * @return 合成结果
     * @throws BusinessException 校验失败
     */
    public MessageComposition compose(String categoryCode, String templateCode, Map<String, Object> params,
                                      String deepLink, Map<String, Object> bizParams, boolean pushEnabled,
                                      String pushTemplateCode) {
        if (isBlank(categoryCode)) {
            throw invalid("categoryCode 缺失");
        }
        if (isBlank(templateCode)) {
            throw invalid("templateCode 缺失");
        }
        messageCategoryRepository.getByCode(categoryCode)
                .orElseThrow(() -> invalid("分类不存在: " + categoryCode));
        MpMsgTemplateDo template = mpMsgTemplateRepository
                .getByCodeAndType(templateCode, MsgConfigValidator.TYPE_MC)
                .orElseThrow(() -> invalid("模板不存在或非 MC: " + templateCode));
        List<String> declared = msgConfigValidator.params(template.getMsgConfig());
        TemplateRenderResult rendered = templateRenderer.render(template.getMsgTitle(), template.getMsgContent(),
                params, declared);
        deepLinkValidator.validate(deepLink);
        Map<String, Object> sanitizedBizParams = sanitizeBizParams(bizParams, declared);
        String validatedPushTemplate = null;
        if (pushEnabled) {
            if (isBlank(pushTemplateCode)) {
                throw invalid("push.enabled=true 时 push.templateCode 必填");
            }
            validatePushTemplate(pushTemplateCode);
            validatedPushTemplate = pushTemplateCode;
        }
        return MessageComposition.builder()
                .categoryCode(categoryCode)
                .templateCode(templateCode)
                .title(rendered.getTitle())
                .content(rendered.getContent())
                .deepLink(deepLink)
                .bizParams(sanitizedBizParams)
                .pushEnabled(pushEnabled)
                .pushTemplateCode(validatedPushTemplate)
                .build();
    }

    /**
     * 校验推送模板必须是 type=MP 且 msg_config 合法。
     *
     * @param pushTemplateCode 推送模板代码
     * @throws BusinessException 模板缺失或类型非法
     */
    public void validatePushTemplate(String pushTemplateCode) {
        MpMsgTemplateDo template = mpMsgTemplateRepository.getByCode(pushTemplateCode)
                .orElseThrow(() -> invalid("推送模板不存在或非 MP: " + pushTemplateCode));
        msgConfigValidator.validate(template.getMsgConfig(), template.getMsgTitle(), template.getMsgContent());
    }

    /**
     * 校验业务键长度。
     *
     * @param bizKey 业务键（可空）
     */
    public void validateBizKey(String bizKey) {
        if (bizKey != null && bizKey.length() > MAX_BIZ_KEY_LENGTH) {
            throw invalid("bizKey 长度不能超过 " + MAX_BIZ_KEY_LENGTH);
        }
    }

    /**
     * 规范化账号列表：去重保序、校验非空与长度、限制单次上限。
     *
     * @param accountIds 账号列表
     * @param required   是否必须非空
     * @return 规范化后的账号列表
     * @throws BusinessException 校验失败
     */
    public List<String> normalizeAccountIds(List<String> accountIds, boolean required) {
        if (accountIds == null || accountIds.isEmpty()) {
            if (required) {
                throw invalid("accountIds 不能为空");
            }
            return List.of();
        }
        int max = Math.max(messageProperties.getSend().getMaxAccountIds(), 1);
        if (accountIds.size() > max) {
            throw invalid("accountIds 单次上限 " + max);
        }
        LinkedHashSet<String> unique = new LinkedHashSet<>();
        for (String accountId : accountIds) {
            if (isBlank(accountId)) {
                throw invalid("accountIds 不能包含空值");
            }
            String trimmed = accountId.trim();
            if (trimmed.length() > MAX_ACCOUNT_LENGTH) {
                throw invalid("accountId 长度不能超过 " + MAX_ACCOUNT_LENGTH);
            }
            unique.add(trimmed);
        }
        return new ArrayList<>(unique);
    }

    /**
     * 计算有效期天数。
     *
     * @param requested 请求天数（可空）
     * @return 有效期天数
     * @throws BusinessException 超过上限
     */
    public int resolveTtlDays(Integer requested) {
        int days = requested == null || requested <= 0
                ? messageProperties.getDefaultTtlDays() : requested;
        int max = messageProperties.getMaxTtlDays();
        if (max > 0 && days > max) {
            throw invalid("有效期天数不能超过 " + max);
        }
        return Math.max(days, 1);
    }

    private Map<String, Object> sanitizeBizParams(Map<String, Object> bizParams, List<String> declared) {
        if (bizParams == null || bizParams.isEmpty()) {
            return null;
        }
        Map<String, Object> sanitized = new LinkedHashMap<>();
        for (Map.Entry<String, Object> entry : bizParams.entrySet()) {
            String key = entry.getKey();
            if (declared == null || !declared.contains(key)) {
                throw invalid("bizParams 含未声明键: " + key);
            }
            Object value = entry.getValue();
            if (value != null && !(value instanceof CharSequence)
                    && !(value instanceof Number) && !(value instanceof Boolean)) {
                throw invalid("bizParams 值仅允许 string/number/boolean: " + key);
            }
            sanitized.put(key, value);
        }
        return sanitized;
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private static BusinessException invalid(String detail) {
        return new BusinessException(UmrErrorCode.INVALID_PARAM, detail);
    }

}
