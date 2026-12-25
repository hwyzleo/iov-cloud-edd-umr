package net.hwyz.iov.cloud.edd.umr.service.application.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.github.pagehelper.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.edd.umr.service.application.dto.cmd.TemplateCreateCmd;
import net.hwyz.iov.cloud.edd.umr.service.application.dto.cmd.TemplateTestPushCmd;
import net.hwyz.iov.cloud.edd.umr.service.application.dto.cmd.TemplateUpdateCmd;
import net.hwyz.iov.cloud.edd.umr.service.application.dto.query.TemplateQuery;
import net.hwyz.iov.cloud.edd.umr.service.application.dto.result.TemplateResult;
import net.hwyz.iov.cloud.edd.umr.service.domain.exception.UmrErrorCode;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.MpMsgTemplateDo;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.service.MsgConfigValidator;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.PushDispatchOutcome;
import net.hwyz.iov.cloud.edd.umr.service.domain.repository.MpMsgTemplateRepository;
import net.hwyz.iov.cloud.edd.umr.service.domain.repository.PushRecordRepository;
import net.hwyz.iov.cloud.edd.umr.service.infrastructure.ratelimit.TestPushRateLimiter;
import net.hwyz.iov.cloud.framework.common.bean.PageResult;
import net.hwyz.iov.cloud.framework.common.exception.BusinessException;
import net.hwyz.iov.cloud.framework.common.exception.CommonErrorCode;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * 模板管理应用服务。
 *
 * @author hwyz_leo
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TemplateAppService {

    private static final String MP_TEMPLATE_TYPE = "MP";
    private static final String MC_TEMPLATE_TYPE = "MC";

    private final MpMsgTemplateRepository mpMsgTemplateRepository;
    private final PushRecordRepository pushRecordRepository;
    private final MsgConfigValidator msgConfigValidator;
    private final PushAppService pushAppService;
    private final TestPushRateLimiter testPushRateLimiter;

    /**
     * 分页查询模板（数据库物理分页）。
     *
     * @param query 查询条件
     * @return 分页结果
     */
    public PageResult<TemplateResult> page(TemplateQuery query) {
        List<MpMsgTemplateDo> list = mpMsgTemplateRepository.page(query.getCode(), query.getName(),
                query.getType(), query.getRowValid());
        List<TemplateResult> items = new ArrayList<>(list.size());
        for (MpMsgTemplateDo template : list) {
            items.add(toResult(template));
        }
        PageResult<TemplateResult> result = new PageResult<>();
        result.setItems(items);
        if (list instanceof Page<?> page) {
            result.setTotal(page.getTotal());
            result.setPage(page.getPageNum());
            result.setSize(page.getPageSize());
        } else {
            result.setTotal(items.size());
            result.setPage(1);
            result.setSize(items.size());
        }
        return result;
    }

    /**
     * 模板详情。
     *
     * @param id 主键
     * @return 模板结果
     */
    public TemplateResult get(Long id) {
        MpMsgTemplateDo template = mpMsgTemplateRepository.getById(id)
                .filter(item -> Boolean.TRUE.equals(item.getRowValid()))
                .orElseThrow(() -> new BusinessException(CommonErrorCode.RESOURCE_NOT_FOUND, "模板不存在"));
        return toResult(template);
    }

    /**
     * 新增模板。
     *
     * @param cmd 新增命令
     * @return 主键
     */
    public Long create(TemplateCreateCmd cmd) {
        String msgConfig = validateAndNormalize(cmd.getName(), cmd.getCode(), cmd.getType(),
                cmd.getMsgTitle(), cmd.getMsgContent(), cmd.getDescription(), cmd.getMsgConfig());
        if (mpMsgTemplateRepository.existsByCode(cmd.getCode(), null)) {
            throw invalid("模板代码已存在: " + cmd.getCode());
        }
        MpMsgTemplateDo template = MpMsgTemplateDo.builder()
                .name(cmd.getName())
                .code(cmd.getCode())
                .type(cmd.getType())
                .msgTitle(cmd.getMsgTitle())
                .msgContent(cmd.getMsgContent())
                .msgConfig(msgConfig)
                .description(cmd.getDescription())
                .modifyBy(cmd.getOperator())
                .build();
        template.init();
        if (!mpMsgTemplateRepository.save(template)) {
            throw invalid("模板新增失败");
        }
        return template.getId();
    }

    /**
     * 修改模板（row_version 乐观锁）。
     *
     * @param cmd 修改命令
     * @return 影响行数
     */
    public int update(TemplateUpdateCmd cmd) {
        if (cmd.getId() == null || cmd.getRowVersion() == null) {
            throw invalid("修改模板必须提供 id 与 rowVersion");
        }
        MpMsgTemplateDo existing = mpMsgTemplateRepository.getById(cmd.getId())
                .filter(item -> Boolean.TRUE.equals(item.getRowValid()))
                .orElseThrow(() -> new BusinessException(CommonErrorCode.RESOURCE_NOT_FOUND, "模板不存在"));
        if (!existing.getType().equals(cmd.getType())) {
            throw invalid("模板类型不可修改: " + existing.getType());
        }
        String msgConfig = validateAndNormalize(cmd.getName(), cmd.getCode(), existing.getType(),
                cmd.getMsgTitle(), cmd.getMsgContent(), cmd.getDescription(), cmd.getMsgConfig());
        if (mpMsgTemplateRepository.existsByCode(cmd.getCode(), cmd.getId())) {
            throw invalid("模板代码已存在: " + cmd.getCode());
        }
        existing.update(cmd.getName(), cmd.getCode(), existing.getType(), cmd.getMsgTitle(),
                cmd.getMsgContent(), msgConfig, cmd.getDescription());
        MpMsgTemplateDo update = MpMsgTemplateDo.builder()
                .id(existing.getId())
                .name(existing.getName())
                .code(existing.getCode())
                .type(existing.getType())
                .msgTitle(existing.getMsgTitle())
                .msgContent(existing.getMsgContent())
                .msgConfig(existing.getMsgConfig())
                .description(existing.getDescription())
                .rowVersion(cmd.getRowVersion())
                .modifyBy(cmd.getOperator())
                .build();
        if (!mpMsgTemplateRepository.update(update)) {
            throw invalid("模板修改失败：版本冲突或记录不存在");
        }
        return 1;
    }

    /**
     * 批量逻辑删除（引用保护）。
     *
     * @param ids      主键数组
     * @param operator 操作员
     * @return 影响行数
     */
    public int delete(Long[] ids, String operator) {
        if (ids == null || ids.length == 0) {
            throw invalid("删除模板必须提供 id");
        }
        List<Long> idList = List.of(ids);
        List<MpMsgTemplateDo> templates = mpMsgTemplateRepository.getByIds(idList);
        if (templates.isEmpty()) {
            throw new BusinessException(CommonErrorCode.RESOURCE_NOT_FOUND, "模板不存在");
        }
        for (MpMsgTemplateDo template : templates) {
            if (pushRecordRepository.existsByTemplateCode(template.getCode())) {
                throw invalid("模板[" + template.getCode() + "]已被投递记录引用，禁止删除");
            }
        }
        return mpMsgTemplateRepository.deleteByIds(idList, operator);
    }

    /**
     * 模板测试推送（限流 + MOBILE 限制 + 不写正式记录）。
     *
     * @param cmd 测试推送命令
     * @return 成功设备数
     */
    public int testPush(TemplateTestPushCmd cmd) {
        if (cmd.getTemplateId() == null || cmd.getAccountId() == null || cmd.getAccountId().isBlank()) {
            throw invalid("测试推送必须提供模板 id 与 accountId");
        }
        MpMsgTemplateDo template = mpMsgTemplateRepository.getById(cmd.getTemplateId())
                .filter(item -> Boolean.TRUE.equals(item.getRowValid()))
                .orElseThrow(() -> new BusinessException(CommonErrorCode.RESOURCE_NOT_FOUND, "模板不存在"));
        if (!MP_TEMPLATE_TYPE.equals(template.getType())) {
            throw invalid("仅推送模板（MP）支持测试推送");
        }
        msgConfigValidator.validate(template.getMsgConfig(), template.getMsgTitle(), template.getMsgContent());
        if (!testPushRateLimiter.tryAcquire(cmd.getOperator(), template.getCode())) {
            throw invalid("测试推送过于频繁，请 10 秒后重试");
        }
        PushDispatchOutcome outcome;
        try {
            outcome = pushAppService.testPush(template, cmd.getAccountId());
        } catch (Exception e) {
            throw invalid("测试推送失败：" + e.getClass().getSimpleName());
        }
        if (!outcome.isHasValidTarget()) {
            throw invalid("测试推送失败：无有效 JPUSH 设备");
        }
        if (!outcome.isDelivered()) {
            throw invalid("测试推送失败：" + outcome.getFailReason());
        }
        return outcome.getSucceeded();
    }

    private String validateAndNormalize(String name, String code, String type, String msgTitle,
                                        String msgContent, String description, JsonNode msgConfig) {
        if (name == null || name.isBlank()) {
            throw invalid("模板名称不能为空");
        }
        if (code == null || code.isBlank()) {
            throw invalid("模板代码不能为空");
        }
        validateLength("模板名称", name, 255);
        validateLength("模板代码", code, 50);
        validateLength("消息标题", msgTitle, 255);
        validateLength("消息内容", msgContent, 4000);
        if (!MP_TEMPLATE_TYPE.equals(type) && !MC_TEMPLATE_TYPE.equals(type)) {
            throw invalid("模板类型仅接受 MP 或 MC");
        }
        if (msgConfig == null || msgConfig.isNull()) {
            throw invalid("msgConfig 不能为空");
        }
        validateLength("备注", description, 255);
        return msgConfigValidator.validate(type, msgConfig.toString(), msgTitle, msgContent);
    }

    private void validateLength(String field, String value, int maxLength) {
        if (value != null && value.length() > maxLength) {
            throw invalid(field + " 长度不能超过 " + maxLength);
        }
    }

    private TemplateResult toResult(MpMsgTemplateDo template) {
        return TemplateResult.builder()
                .id(template.getId())
                .name(template.getName())
                .code(template.getCode())
                .type(template.getType())
                .msgTitle(template.getMsgTitle())
                .msgContent(template.getMsgContent())
                .msgConfig(template.getMsgConfig())
                .description(template.getDescription())
                .rowVersion(template.getRowVersion())
                .rowValid(template.getRowValid())
                .createTime(template.getCreateTime())
                .modifyTime(template.getModifyTime())
                .build();
    }

    private static BusinessException invalid(String detail) {
        return new BusinessException(UmrErrorCode.INVALID_PARAM, detail);
    }

}
