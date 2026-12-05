package net.hwyz.iov.cloud.edd.umr.service.application.service;

import com.github.pagehelper.Page;
import lombok.RequiredArgsConstructor;
import net.hwyz.iov.cloud.edd.umr.service.application.dto.result.MessageRecordResult;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.MessageRecordItemDo;
import net.hwyz.iov.cloud.edd.umr.service.domain.query.MessageRecordQuery;
import net.hwyz.iov.cloud.edd.umr.service.domain.repository.MessageRecipientRepository;
import net.hwyz.iov.cloud.framework.common.bean.PageResult;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * MPT 发送记录查询应用服务（只读、白名单字段）。
 *
 * @author hwyz_leo
 */
@Service
@RequiredArgsConstructor
public class MessageRecordAppService {

    private final MessageRecipientRepository messageRecipientRepository;

    /**
     * 分页查询发送记录（数据库物理分页，条件下沉 SQL）。
     *
     * @param query 查询条件
     * @return 分页结果
     */
    public PageResult<MessageRecordResult> page(MessageRecordQuery query) {
        List<MessageRecordItemDo> list = messageRecipientRepository.pageRecord(query);
        List<MessageRecordResult> items = new ArrayList<>(list.size());
        for (MessageRecordItemDo record : list) {
            items.add(toResult(record));
        }
        PageResult<MessageRecordResult> result = new PageResult<>();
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

    private MessageRecordResult toResult(MessageRecordItemDo record) {
        return MessageRecordResult.builder()
                .id(record.getId())
                .messageId(record.getMessageId())
                .accountId(record.getAccountId())
                .categoryCode(record.getCategoryCode())
                .categoryName(record.getCategoryName())
                .title(record.getTitle())
                .messageState(record.getMessageState())
                .publishTime(record.getPublishTime())
                .expireTime(record.getExpireTime())
                .readTime(record.getReadTime())
                .pushRecordId(record.getPushRecordId())
                .createTime(record.getCreateTime())
                .rowValid(record.getRowValid())
                .build();
    }

}
