package net.hwyz.iov.cloud.edd.umr.service.adapter.web.assembler;

import net.hwyz.iov.cloud.edd.umr.service.adapter.web.vo.MessageCategoryItemVo;
import net.hwyz.iov.cloud.edd.umr.service.adapter.web.vo.MessageItemVo;
import net.hwyz.iov.cloud.edd.umr.service.adapter.web.vo.MessagePageVo;
import net.hwyz.iov.cloud.edd.umr.service.adapter.web.vo.MessageUnreadCategoryVo;
import net.hwyz.iov.cloud.edd.umr.service.adapter.web.vo.MessageUnreadCountVo;
import net.hwyz.iov.cloud.edd.umr.service.application.dto.result.MessageCategoryResult;
import net.hwyz.iov.cloud.edd.umr.service.application.dto.result.MessageInboxItemResult;
import net.hwyz.iov.cloud.edd.umr.service.application.dto.result.MessageInboxPageResult;
import net.hwyz.iov.cloud.edd.umr.service.application.dto.result.MessageUnreadCategoryResult;
import net.hwyz.iov.cloud.edd.umr.service.application.dto.result.MessageUnreadResult;

import java.util.ArrayList;
import java.util.List;

/**
 * APP 消息中心结果装配器。
 *
 * @author hwyz_leo
 */
public final class MobileMessageAssembler {

    private MobileMessageAssembler() {
    }

    /**
     * 列表项结果转 VO。
     *
     * @param result 结果
     * @return VO
     */
    public static MessageItemVo fromItemResult(MessageInboxItemResult result) {
        if (result == null) {
            return null;
        }
        MessageItemVo vo = new MessageItemVo();
        vo.setId(result.getId());
        vo.setMessageId(result.getMessageId());
        vo.setCategoryCode(result.getCategoryCode());
        vo.setCategoryName(result.getCategoryName());
        vo.setTitle(result.getTitle());
        vo.setContent(result.getContent());
        vo.setPublishTime(result.getPublishTime());
        vo.setRead(result.isRead());
        vo.setDeepLink(result.getDeepLink());
        vo.setBizParams(result.getBizParams());
        return vo;
    }

    /**
     * 分页结果转 VO。
     *
     * @param result 分页结果
     * @return VO
     */
    public static MessagePageVo fromPageResult(MessageInboxPageResult result) {
        if (result == null) {
            return null;
        }
        MessagePageVo vo = new MessagePageVo();
        List<MessageItemVo> items = new ArrayList<>(result.getItems().size());
        for (MessageInboxItemResult item : result.getItems()) {
            items.add(fromItemResult(item));
        }
        vo.setItems(items);
        vo.setNextCursor(result.getNextCursor());
        return vo;
    }

    /**
     * 未读数结果转 VO。
     *
     * @param result 未读数结果
     * @return VO
     */
    public static MessageUnreadCountVo fromUnreadResult(MessageUnreadResult result) {
        if (result == null) {
            return null;
        }
        MessageUnreadCountVo vo = new MessageUnreadCountVo();
        vo.setTotal(result.getTotal());
        List<MessageUnreadCategoryVo> categories = new ArrayList<>(result.getCategories().size());
        for (MessageUnreadCategoryResult category : result.getCategories()) {
            MessageUnreadCategoryVo item = new MessageUnreadCategoryVo();
            item.setCode(category.getCode());
            item.setCount(category.getCount());
            categories.add(item);
        }
        vo.setCategories(categories);
        return vo;
    }

    /**
     * 分类结果转 VO。
     *
     * @param results 分类结果
     * @return VO 列表
     */
    public static List<MessageCategoryItemVo> fromCategoryResults(List<MessageCategoryResult> results) {
        List<MessageCategoryItemVo> items = new ArrayList<>(results.size());
        for (MessageCategoryResult result : results) {
            MessageCategoryItemVo vo = new MessageCategoryItemVo();
            vo.setCode(result.getCode());
            vo.setName(result.getName());
            vo.setSort(result.getSort());
            vo.setUnreadCount(result.getUnreadCount() == null ? 0L : result.getUnreadCount());
            items.add(vo);
        }
        return items;
    }

}
