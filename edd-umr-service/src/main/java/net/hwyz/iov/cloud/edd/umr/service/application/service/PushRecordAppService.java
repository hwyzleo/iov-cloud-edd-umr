package net.hwyz.iov.cloud.edd.umr.service.application.service;

import com.github.pagehelper.Page;
import lombok.RequiredArgsConstructor;
import net.hwyz.iov.cloud.edd.umr.service.application.dto.result.PushRecordResult;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.PushRecordDo;
import net.hwyz.iov.cloud.edd.umr.service.domain.query.PushRecordQuery;
import net.hwyz.iov.cloud.edd.umr.service.domain.repository.PushRecordRepository;
import net.hwyz.iov.cloud.framework.common.bean.PageResult;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * MPT 投递记录查询应用服务（只读，不实现调用方状态查询）。
 *
 * @author hwyz_leo
 */
@Service
@RequiredArgsConstructor
public class PushRecordAppService {

    private final PushRecordRepository pushRecordRepository;

    /**
     * 分页查询投递记录（数据库物理分页）。
     *
     * @param query 查询条件
     * @return 分页结果（敏感字段白名单）
     */
    public PageResult<PushRecordResult> page(PushRecordQuery query) {
        List<PushRecordDo> list = pushRecordRepository.page(query);
        List<PushRecordResult> items = new ArrayList<>(list.size());
        for (PushRecordDo record : list) {
            items.add(PushRecordResult.builder()
                    .operationId(record.getOperationId())
                    .eventType(record.getEventType())
                    .accountId(record.getTargetAccountId())
                    .bizKey(record.getBizKey())
                    .templateCode(record.getTemplateCode())
                    .state(record.getPushState() == null ? null : record.getPushState().name())
                    .retryCount(record.getRetryCount())
                    .nextRetryTime(record.getNextRetryTime())
                    .externalCode(record.getExternalCode())
                    .externalMsgId(record.getExternalMsgId())
                    .failReason(record.getFailReason())
                    .occurredAt(record.getOccurredAt())
                    .createTime(record.getCreateTime())
                    .sentTime(record.getSentTime())
                    .finishTime(record.getFinishTime())
                    .expireTime(record.getExpireTime())
                    .vinMasked(record.getVinMasked())
                    .build());
        }
        PageResult<PushRecordResult> result = new PageResult<>();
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

}
