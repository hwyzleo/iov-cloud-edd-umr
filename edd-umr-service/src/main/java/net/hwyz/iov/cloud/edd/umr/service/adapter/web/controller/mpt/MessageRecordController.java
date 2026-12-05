package net.hwyz.iov.cloud.edd.umr.service.adapter.web.controller.mpt;

import cn.hutool.core.util.StrUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.edd.umr.service.adapter.web.assembler.MptMessageAssembler;
import net.hwyz.iov.cloud.edd.umr.service.adapter.web.util.OperatorUtil;
import net.hwyz.iov.cloud.edd.umr.service.adapter.web.util.TimeParamParser;
import net.hwyz.iov.cloud.edd.umr.service.adapter.web.vo.MptMessageRecordQueryVo;
import net.hwyz.iov.cloud.edd.umr.service.adapter.web.vo.MptMessageRecordVo;
import net.hwyz.iov.cloud.edd.umr.service.application.dto.result.MessageRecordResult;
import net.hwyz.iov.cloud.edd.umr.service.application.service.MessageRecordAppService;
import net.hwyz.iov.cloud.edd.umr.service.domain.exception.UmrErrorCode;
import net.hwyz.iov.cloud.edd.umr.service.domain.query.MessageRecordQuery;
import net.hwyz.iov.cloud.framework.common.bean.ApiResponse;
import net.hwyz.iov.cloud.framework.common.bean.PageResult;
import net.hwyz.iov.cloud.framework.common.exception.BusinessException;
import net.hwyz.iov.cloud.framework.security.annotation.RequiresPermissions;
import net.hwyz.iov.cloud.framework.web.controller.BaseController;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;

/**
 * MPT 发送记录查询接口（只读）。
 *
 * @author hwyz_leo
 */
@Slf4j
@RestController
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "umr.message", name = "enabled", havingValue = "true", matchIfMissing = true)
@RequestMapping("/api/mpt/message-record/v1")
public class MessageRecordController extends BaseController {

    private final MessageRecordAppService messageRecordAppService;

    /**
     * 分页查询发送记录（数据库物理分页，条件下沉 SQL）。
     *
     * @param query 查询条件
     * @return 发送记录分页（白名单字段）
     */
    @RequiresPermissions("umr:message-record:list")
    @GetMapping("/page")
    public ApiResponse<PageResult<MptMessageRecordVo>> page(MptMessageRecordQueryVo query) {
        log.info("管理后台用户[{}]分页查询消息发送记录", OperatorUtil.currentOperator());
        String readState = query.getReadState();
        if (StrUtil.isNotBlank(readState) && !"READ".equals(readState) && !"UNREAD".equals(readState)) {
            throw new BusinessException(UmrErrorCode.INVALID_PARAM, "readState 仅接受 READ 或 UNREAD");
        }
        startPage();
        PageResult<MessageRecordResult> source = messageRecordAppService.page(MessageRecordQuery.builder()
                .messageId(query.getMessageId())
                .accountId(query.getAccountId())
                .categoryCode(query.getCategoryCode())
                .readState(StrUtil.isBlank(readState) ? null : readState)
                .beginTime(TimeParamParser.parseStart(query.resolveBeginTime()))
                .endTime(TimeParamParser.parseEnd(query.resolveEndTime()))
                .rowValid(query.effectiveRowValid())
                .build());
        List<MptMessageRecordVo> items = new ArrayList<>(source.getItems().size());
        for (MessageRecordResult result : source.getItems()) {
            items.add(MptMessageAssembler.fromRecordResult(result));
        }
        PageResult<MptMessageRecordVo> page = new PageResult<>();
        page.setItems(items);
        page.setTotal(source.getTotal());
        page.setPage(source.getPage());
        page.setSize(source.getSize());
        return ApiResponse.ok(page);
    }

}
