package net.hwyz.iov.cloud.edd.umr.service.adapter.web.controller.mpt;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.edd.umr.service.adapter.web.assembler.MptMessageAssembler;
import net.hwyz.iov.cloud.edd.umr.service.adapter.web.util.OperatorUtil;
import net.hwyz.iov.cloud.edd.umr.service.adapter.web.vo.MptMessageCategoryQueryVo;
import net.hwyz.iov.cloud.edd.umr.service.adapter.web.vo.MptMessageCategoryVo;
import net.hwyz.iov.cloud.edd.umr.service.application.dto.result.MessageCategoryResult;
import net.hwyz.iov.cloud.edd.umr.service.application.service.MessageCategoryAppService;
import net.hwyz.iov.cloud.framework.audit.annotation.Log;
import net.hwyz.iov.cloud.framework.audit.enums.BusinessType;
import net.hwyz.iov.cloud.framework.common.bean.ApiResponse;
import net.hwyz.iov.cloud.framework.common.bean.PageResult;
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
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;

/**
 * MPT 消息分类管理接口。
 *
 * @author hwyz_leo
 */
@Slf4j
@RestController
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "umr.message", name = "enabled", havingValue = "true", matchIfMissing = true)
@RequestMapping("/api/mpt/message-category/v1")
public class MessageCategoryController extends BaseController {

    private final MessageCategoryAppService messageCategoryAppService;

    /**
     * 分页查询分类（数据库物理分页）。
     *
     * @param query 查询条件
     * @return 分类分页
     */
    @RequiresPermissions("umr:message-category:list")
    @GetMapping("/page")
    public ApiResponse<PageResult<MptMessageCategoryVo>> page(MptMessageCategoryQueryVo query) {
        log.info("管理后台用户[{}]分页查询消息分类", OperatorUtil.currentOperator());
        startPage();
        PageResult<MessageCategoryResult> source = messageCategoryAppService.page(query.getCode(),
                query.getName(), query.effectiveRowValid());
        List<MptMessageCategoryVo> items = new ArrayList<>(source.getItems().size());
        for (MessageCategoryResult result : source.getItems()) {
            items.add(MptMessageAssembler.fromCategoryResult(result));
        }
        PageResult<MptMessageCategoryVo> page = new PageResult<>();
        page.setItems(items);
        page.setTotal(source.getTotal());
        page.setPage(source.getPage());
        page.setSize(source.getSize());
        return ApiResponse.ok(page);
    }

    /**
     * 分类详情。
     *
     * @param id 主键
     * @return 分类详情
     */
    @RequiresPermissions("umr:message-category:list")
    @GetMapping("/{id}")
    public ApiResponse<MptMessageCategoryVo> getInfo(@PathVariable Long id) {
        log.info("管理后台用户[{}]查询消息分类[{}]", OperatorUtil.currentOperator(), id);
        return ApiResponse.ok(MptMessageAssembler.fromCategoryResult(messageCategoryAppService.get(id)));
    }

    /**
     * 新增分类。
     *
     * @param vo 分类 VO
     * @return 主键
     */
    @Log(title = "消息分类管理", businessType = BusinessType.INSERT)
    @RequiresPermissions("umr:message-category:add")
    @PostMapping
    public ApiResponse<Long> add(@RequestBody MptMessageCategoryVo vo) {
        String operator = OperatorUtil.currentOperator();
        log.info("管理后台用户[{}]新增消息分类[{}]", operator, vo.getCode());
        return ApiResponse.ok(messageCategoryAppService.create(
                MptMessageAssembler.toCategoryCreateCmd(vo, operator)));
    }

    /**
     * 修改分类（code 不可改，row_version 乐观锁）。
     *
     * @param vo 分类 VO
     * @return 影响行数
     */
    @Log(title = "消息分类管理", businessType = BusinessType.UPDATE)
    @RequiresPermissions("umr:message-category:edit")
    @PutMapping
    public ApiResponse<Integer> edit(@RequestBody MptMessageCategoryVo vo) {
        String operator = OperatorUtil.currentOperator();
        log.info("管理后台用户[{}]修改消息分类[{}]", operator, vo.getCode());
        return ApiResponse.ok(messageCategoryAppService.update(
                MptMessageAssembler.toCategoryUpdateCmd(vo, operator)));
    }

    /**
     * 批量逻辑删除分类（引用保护）。
     *
     * @param ids 主键数组
     * @return 影响行数
     */
    @Log(title = "消息分类管理", businessType = BusinessType.DELETE)
    @RequiresPermissions("umr:message-category:remove")
    @DeleteMapping("/{ids}")
    public ApiResponse<Integer> remove(@PathVariable Long[] ids) {
        String operator = OperatorUtil.currentOperator();
        log.info("管理后台用户[{}]删除消息分类[{}]", operator, (Object) ids);
        return ApiResponse.ok(messageCategoryAppService.delete(ids, operator));
    }

}
