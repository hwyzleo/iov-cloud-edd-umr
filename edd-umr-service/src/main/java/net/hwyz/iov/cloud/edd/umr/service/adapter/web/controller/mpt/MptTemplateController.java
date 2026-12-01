package net.hwyz.iov.cloud.edd.umr.service.adapter.web.controller.mpt;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.edd.umr.service.adapter.web.assembler.MptTemplateAssembler;
import net.hwyz.iov.cloud.edd.umr.service.adapter.web.util.OperatorUtil;
import net.hwyz.iov.cloud.edd.umr.service.adapter.web.vo.MptTemplateQueryVo;
import net.hwyz.iov.cloud.edd.umr.service.adapter.web.vo.MptTemplateVo;
import net.hwyz.iov.cloud.edd.umr.service.adapter.web.vo.MptTestPushVo;
import net.hwyz.iov.cloud.edd.umr.service.application.dto.cmd.TemplateTestPushCmd;
import net.hwyz.iov.cloud.edd.umr.service.application.dto.query.TemplateQuery;
import net.hwyz.iov.cloud.edd.umr.service.application.dto.result.TemplateResult;
import net.hwyz.iov.cloud.edd.umr.service.application.service.TemplateAppService;
import net.hwyz.iov.cloud.framework.audit.annotation.Log;
import net.hwyz.iov.cloud.framework.audit.enums.BusinessType;
import net.hwyz.iov.cloud.framework.common.bean.ApiResponse;
import net.hwyz.iov.cloud.framework.common.bean.PageResult;
import net.hwyz.iov.cloud.framework.security.annotation.RequiresPermissions;
import net.hwyz.iov.cloud.framework.web.controller.BaseController;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;

/**
 * 消息模板管理接口（MPT）。
 *
 * @author hwyz_leo
 */
@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/mpt/template/v1")
public class MptTemplateController extends BaseController {

    private final TemplateAppService templateAppService;

    /**
     * 分页查询模板（数据库物理分页）。
     *
     * @param query 查询条件
     * @return 模板分页
     */
    @RequiresPermissions("umr:template:list")
    @GetMapping("/page")
    public ApiResponse<PageResult<MptTemplateVo>> page(MptTemplateQueryVo query) {
        log.info("管理后台用户[{}]分页查询消息模板", OperatorUtil.currentOperator());
        startPage();
        PageResult<TemplateResult> source = templateAppService.page(TemplateQuery.builder()
                .code(query.getCode())
                .name(query.getName())
                .type(query.getType())
                .rowValid(query.effectiveRowValid())
                .build());
        List<MptTemplateVo> items = new ArrayList<>(source.getItems().size());
        for (TemplateResult result : source.getItems()) {
            items.add(MptTemplateAssembler.fromResult(result));
        }
        PageResult<MptTemplateVo> page = new PageResult<>();
        page.setItems(items);
        page.setTotal(source.getTotal());
        page.setPage(source.getPage());
        page.setSize(source.getSize());
        return ApiResponse.ok(page);
    }

    /**
     * 模板详情。
     *
     * @param id 主键
     * @return 模板详情
     */
    @RequiresPermissions("umr:template:list")
    @GetMapping("/{id}")
    public ApiResponse<MptTemplateVo> getInfo(@PathVariable Long id) {
        log.info("管理后台用户[{}]查询消息模板[{}]", OperatorUtil.currentOperator(), id);
        return ApiResponse.ok(MptTemplateAssembler.fromResult(templateAppService.get(id)));
    }

    /**
     * 新增模板。
     *
     * @param vo 模板 VO
     * @return 主键
     */
    @Log(title = "消息模板管理", businessType = BusinessType.INSERT, excludeParamNames = {"msgConfig"})
    @RequiresPermissions("umr:template:add")
    @PostMapping
    public ApiResponse<Long> add(@RequestBody MptTemplateVo vo) {
        String operator = OperatorUtil.currentOperator();
        log.info("管理后台用户[{}]新增消息模板[{}]", operator, vo.getCode());
        return ApiResponse.ok(templateAppService.create(MptTemplateAssembler.toCreateCmd(vo, operator)));
    }

    /**
     * 修改模板（row_version 乐观锁）。
     *
     * @param vo 模板 VO
     * @return 影响行数
     */
    @Log(title = "消息模板管理", businessType = BusinessType.UPDATE, excludeParamNames = {"msgConfig"})
    @RequiresPermissions("umr:template:edit")
    @PutMapping
    public ApiResponse<Integer> edit(@RequestBody MptTemplateVo vo) {
        String operator = OperatorUtil.currentOperator();
        log.info("管理后台用户[{}]修改消息模板[{}]", operator, vo.getCode());
        return ApiResponse.ok(templateAppService.update(MptTemplateAssembler.toUpdateCmd(vo, operator)));
    }

    /**
     * 批量逻辑删除模板（引用保护）。
     *
     * @param ids 主键数组
     * @return 影响行数
     */
    @Log(title = "消息模板管理", businessType = BusinessType.DELETE)
    @RequiresPermissions("umr:template:remove")
    @DeleteMapping("/{ids}")
    public ApiResponse<Integer> remove(@PathVariable Long[] ids) {
        String operator = OperatorUtil.currentOperator();
        log.info("管理后台用户[{}]删除消息模板[{}]", operator, (Object) ids);
        return ApiResponse.ok(templateAppService.delete(ids, operator));
    }

    /**
     * 模板测试推送（不写正式记录、不自动重试）。
     *
     * @param id  模板主键
     * @param vo  测试推送请求
     * @return 成功设备数
     */
    @Log(title = "消息模板管理", businessType = BusinessType.OTHER)
    @RequiresPermissions("umr:template:test")
    @PostMapping("/{id}/test-push")
    public ApiResponse<Integer> testPush(@PathVariable Long id, @Validated @RequestBody MptTestPushVo vo) {
        String operator = OperatorUtil.currentOperator();
        log.info("管理后台用户[{}]测试推送模板[{}]账号[{}]", operator, id, vo.getAccountId());
        return ApiResponse.ok(templateAppService.testPush(TemplateTestPushCmd.builder()
                .templateId(id)
                .accountId(vo.getAccountId())
                .operator(operator)
                .build()));
    }

}
