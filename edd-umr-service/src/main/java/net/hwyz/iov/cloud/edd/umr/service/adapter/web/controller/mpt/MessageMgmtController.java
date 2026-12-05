package net.hwyz.iov.cloud.edd.umr.service.adapter.web.controller.mpt;

import cn.hutool.core.util.StrUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.edd.umr.service.adapter.web.assembler.MptMessageAssembler;
import net.hwyz.iov.cloud.edd.umr.service.adapter.web.util.OperatorUtil;
import net.hwyz.iov.cloud.edd.umr.service.adapter.web.util.TimeParamParser;
import net.hwyz.iov.cloud.edd.umr.service.adapter.web.vo.MptMessageQueryVo;
import net.hwyz.iov.cloud.edd.umr.service.adapter.web.vo.MptMessageVo;
import net.hwyz.iov.cloud.edd.umr.service.application.dto.result.MessageResult;
import net.hwyz.iov.cloud.edd.umr.service.application.service.MessageMgmtAppService;
import net.hwyz.iov.cloud.edd.umr.service.domain.exception.UmrErrorCode;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.MessageSource;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.MessageState;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.MessageTargetType;
import net.hwyz.iov.cloud.edd.umr.service.domain.query.MessageQuery;
import net.hwyz.iov.cloud.framework.audit.annotation.Log;
import net.hwyz.iov.cloud.framework.audit.enums.BusinessType;
import net.hwyz.iov.cloud.framework.common.bean.ApiResponse;
import net.hwyz.iov.cloud.framework.common.bean.PageResult;
import net.hwyz.iov.cloud.framework.common.exception.BusinessException;
import net.hwyz.iov.cloud.framework.security.annotation.RequiresPermissions;
import net.hwyz.iov.cloud.framework.web.controller.BaseController;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;

/**
 * MPT 消息管理接口（草稿编辑、发布、撤回、删除）。
 *
 * @author hwyz_leo
 */
@Slf4j
@RestController
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "umr.message", name = "enabled", havingValue = "true", matchIfMissing = true)
@RequestMapping("/api/mpt/message/v1")
public class MessageMgmtController extends BaseController {

    private final MessageMgmtAppService messageMgmtAppService;

    /**
     * 分页查询消息（数据库物理分页）。
     *
     * @param query 查询条件
     * @return 消息分页
     */
    @RequiresPermissions("umr:message:list")
    @GetMapping("/page")
    public ApiResponse<PageResult<MptMessageVo>> page(MptMessageQueryVo query) {
        log.info("管理后台用户[{}]分页查询消息中心消息", OperatorUtil.currentOperator());
        MessageState state = null;
        if (StrUtil.isNotBlank(query.getState())) {
            state = MessageState.of(query.getState());
            if (state == null) {
                throw new BusinessException(UmrErrorCode.INVALID_PARAM, "state 非法: " + query.getState());
            }
        }
        MessageSource source = null;
        if (StrUtil.isNotBlank(query.getSource())) {
            source = MessageSource.of(query.getSource());
            if (source == null) {
                throw new BusinessException(UmrErrorCode.INVALID_PARAM, "source 非法: " + query.getSource());
            }
        }
        MessageTargetType targetType = null;
        if (StrUtil.isNotBlank(query.getTargetType())) {
            targetType = MessageTargetType.of(query.getTargetType());
            if (targetType == null) {
                throw new BusinessException(UmrErrorCode.INVALID_PARAM,
                        "targetType 非法: " + query.getTargetType());
            }
        }
        startPage();
        PageResult<MessageResult> sourcePage = messageMgmtAppService.page(MessageQuery.builder()
                .categoryCode(query.getCategoryCode())
                .templateCode(query.getTemplateCode())
                .state(state)
                .source(source)
                .targetType(targetType)
                .title(query.getTitle())
                .bizKey(query.getBizKey())
                .beginTime(TimeParamParser.parseStart(query.resolveBeginTime()))
                .endTime(TimeParamParser.parseEnd(query.resolveEndTime()))
                .rowValid(query.effectiveRowValid())
                .build());
        List<MptMessageVo> items = new ArrayList<>(sourcePage.getItems().size());
        for (MessageResult result : sourcePage.getItems()) {
            items.add(MptMessageAssembler.fromResult(result));
        }
        PageResult<MptMessageVo> page = new PageResult<>();
        page.setItems(items);
        page.setTotal(sourcePage.getTotal());
        page.setPage(sourcePage.getPage());
        page.setSize(sourcePage.getSize());
        return ApiResponse.ok(page);
    }

    /**
     * 消息详情。
     *
     * @param id 主键
     * @return 消息详情
     */
    @RequiresPermissions("umr:message:list")
    @GetMapping("/{id}")
    public ApiResponse<MptMessageVo> getInfo(@PathVariable Long id) {
        log.info("管理后台用户[{}]查询消息中心消息[{}]", OperatorUtil.currentOperator(), id);
        return ApiResponse.ok(MptMessageAssembler.fromResult(messageMgmtAppService.get(id)));
    }

    /**
     * 新增消息（落为 DRAFT）。
     *
     * @param vo 消息 VO
     * @return 主键
     */
    @Log(title = "消息中心管理", businessType = BusinessType.INSERT, excludeParamNames = {"params", "bizParams", "targetAccountIds"})
    @RequiresPermissions("umr:message:add")
    @PostMapping
    public ApiResponse<Long> add(@RequestBody MptMessageVo vo) {
        String operator = OperatorUtil.currentOperator();
        log.info("管理后台用户[{}]新增消息中心消息 categoryCode={} templateCode={}",
                operator, vo.getCategoryCode(), vo.getTemplateCode());
        return ApiResponse.ok(messageMgmtAppService.create(MptMessageAssembler.toCreateCmd(vo, operator)));
    }

    /**
     * 修改消息（仅 DRAFT，row_version 乐观锁）。
     *
     * @param vo 消息 VO
     * @return 影响行数
     */
    @Log(title = "消息中心管理", businessType = BusinessType.UPDATE, excludeParamNames = {"params", "bizParams", "targetAccountIds"})
    @RequiresPermissions("umr:message:edit")
    @PutMapping
    public ApiResponse<Integer> edit(@RequestBody MptMessageVo vo) {
        String operator = OperatorUtil.currentOperator();
        log.info("管理后台用户[{}]修改消息中心消息[{}]", operator, vo.getId());
        return ApiResponse.ok(messageMgmtAppService.update(MptMessageAssembler.toUpdateCmd(vo, operator)));
    }

    /**
     * 发布草稿。
     *
     * @param id         主键
     * @param rowVersion 记录版本（可空，默认使用当前版本）
     * @return 影响行数
     */
    @Log(title = "消息中心管理", businessType = BusinessType.UPDATE)
    @RequiresPermissions("umr:message:publish")
    @PostMapping("/{id}/publish")
    public ApiResponse<Integer> publish(@PathVariable Long id,
                                        @RequestParam(required = false) Integer rowVersion) {
        String operator = OperatorUtil.currentOperator();
        log.info("管理后台用户[{}]发布消息中心消息[{}]", operator, id);
        return ApiResponse.ok(messageMgmtAppService.publish(id, rowVersion, operator));
    }

    /**
     * 撤回已发布消息。
     *
     * @param id         主键
     * @param rowVersion 记录版本（可空，默认使用当前版本）
     * @return 影响行数
     */
    @Log(title = "消息中心管理", businessType = BusinessType.UPDATE)
    @RequiresPermissions("umr:message:publish")
    @PostMapping("/{id}/revoke")
    public ApiResponse<Integer> revoke(@PathVariable Long id,
                                       @RequestParam(required = false) Integer rowVersion) {
        String operator = OperatorUtil.currentOperator();
        log.info("管理后台用户[{}]撤回消息中心消息[{}]", operator, id);
        return ApiResponse.ok(messageMgmtAppService.revoke(id, rowVersion, operator));
    }

    /**
     * 批量逻辑删除草稿。
     *
     * @param ids 主键数组
     * @return 影响行数
     */
    @Log(title = "消息中心管理", businessType = BusinessType.DELETE)
    @RequiresPermissions("umr:message:remove")
    @DeleteMapping("/{ids}")
    public ApiResponse<Integer> remove(@PathVariable Long[] ids) {
        String operator = OperatorUtil.currentOperator();
        log.info("管理后台用户[{}]删除消息中心消息[{}]", operator, (Object) ids);
        return ApiResponse.ok(messageMgmtAppService.remove(ids, operator));
    }

}
