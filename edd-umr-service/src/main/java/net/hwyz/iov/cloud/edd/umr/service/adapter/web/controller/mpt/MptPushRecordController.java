package net.hwyz.iov.cloud.edd.umr.service.adapter.web.controller.mpt;

import cn.hutool.core.util.StrUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.edd.umr.service.adapter.web.assembler.MptPushRecordAssembler;
import net.hwyz.iov.cloud.edd.umr.service.adapter.web.util.OperatorUtil;
import net.hwyz.iov.cloud.edd.umr.service.adapter.web.util.TimeParamParser;
import net.hwyz.iov.cloud.edd.umr.service.adapter.web.vo.MptPushRecordQueryVo;
import net.hwyz.iov.cloud.edd.umr.service.adapter.web.vo.MptPushRecordVo;
import net.hwyz.iov.cloud.edd.umr.service.application.dto.result.PushRecordResult;
import net.hwyz.iov.cloud.edd.umr.service.application.service.PushRecordAppService;
import net.hwyz.iov.cloud.edd.umr.service.domain.exception.UmrErrorCode;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.PushState;
import net.hwyz.iov.cloud.edd.umr.service.domain.query.PushRecordQuery;
import net.hwyz.iov.cloud.framework.common.bean.ApiResponse;
import net.hwyz.iov.cloud.framework.common.bean.PageResult;
import net.hwyz.iov.cloud.framework.common.exception.BusinessException;
import net.hwyz.iov.cloud.framework.security.annotation.RequiresPermissions;
import net.hwyz.iov.cloud.framework.web.controller.BaseController;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;

/**
 * MPT 投递记录查询接口（只读，不实现调用方状态查询）。
 *
 * @author hwyz_leo
 */
@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/mpt/push-record/v1")
public class MptPushRecordController extends BaseController {

    private final PushRecordAppService pushRecordAppService;

    /**
     * 分页查询投递记录（数据库物理分页）。
     *
     * @param query 查询条件
     * @return 投递记录分页
     */
    @RequiresPermissions("umr:push-record:list")
    @GetMapping("/page")
    public ApiResponse<PageResult<MptPushRecordVo>> page(MptPushRecordQueryVo query) {
        log.info("管理后台用户[{}]分页查询投递记录", OperatorUtil.currentOperator());
        PushState state = null;
        if (StrUtil.isNotBlank(query.getState())) {
            state = PushState.of(query.getState());
            if (state == null) {
                throw new BusinessException(UmrErrorCode.INVALID_PARAM, "state 非法: " + query.getState());
            }
        }
        startPage();
        PageResult<PushRecordResult> source = pushRecordAppService.page(PushRecordQuery.builder()
                .operationId(query.getOperationId())
                .accountId(query.getAccountId())
                .state(state)
                .eventType(query.getEventType())
                .bizKey(query.getBizKey())
                .beginTime(TimeParamParser.parseStart(query.resolveBeginTime()))
                .endTime(TimeParamParser.parseEnd(query.resolveEndTime()))
                .build());
        List<MptPushRecordVo> items = new ArrayList<>(source.getItems().size());
        for (PushRecordResult result : source.getItems()) {
            items.add(MptPushRecordAssembler.fromResult(result));
        }
        PageResult<MptPushRecordVo> page = new PageResult<>();
        page.setItems(items);
        page.setTotal(source.getTotal());
        page.setPage(source.getPage());
        page.setSize(source.getSize());
        return ApiResponse.ok(page);
    }

    /**
     * 投递记录详情（只读，白名单字段）。
     *
     * @param id 主键
     * @return 投递记录详情
     */
    @RequiresPermissions("umr:push-record:list")
    @GetMapping("/{id}")
    public ApiResponse<MptPushRecordVo> getInfo(@PathVariable Long id) {
        if (id == null || id <= 0) {
            throw new BusinessException(UmrErrorCode.INVALID_PARAM, "id 非法: " + id);
        }
        log.info("管理后台用户[{}]查询投递记录[{}]", OperatorUtil.currentOperator(), id);
        return ApiResponse.ok(MptPushRecordAssembler.fromResult(pushRecordAppService.get(id)));
    }

}
