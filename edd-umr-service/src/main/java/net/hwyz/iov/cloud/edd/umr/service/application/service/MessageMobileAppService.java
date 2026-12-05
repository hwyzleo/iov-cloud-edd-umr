package net.hwyz.iov.cloud.edd.umr.service.application.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.edd.umr.service.application.dto.result.MessageCategoryResult;
import net.hwyz.iov.cloud.edd.umr.service.application.dto.result.MessageInboxItemResult;
import net.hwyz.iov.cloud.edd.umr.service.application.dto.result.MessageInboxPageResult;
import net.hwyz.iov.cloud.edd.umr.service.application.dto.result.MessageUnreadCategoryResult;
import net.hwyz.iov.cloud.edd.umr.service.application.dto.result.MessageUnreadResult;
import net.hwyz.iov.cloud.edd.umr.service.domain.exception.MobileIdentityUnavailableException;
import net.hwyz.iov.cloud.edd.umr.service.domain.exception.UmrErrorCode;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.MessageCategoryDo;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.MessageInboxItemDo;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.MessageCursor;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.MessageUnreadCount;
import net.hwyz.iov.cloud.edd.umr.service.domain.repository.MessageCategoryRepository;
import net.hwyz.iov.cloud.edd.umr.service.domain.repository.MessageRecipientRepository;
import net.hwyz.iov.cloud.edd.umr.service.infrastructure.config.MessageProperties;
import net.hwyz.iov.cloud.framework.common.exception.BusinessException;
import net.hwyz.iov.cloud.framework.common.exception.CommonErrorCode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * APP 消息中心应用服务：分类、游标分页、未读数、已读、删除与详情。
 * <p>
 * accountId 恒由调用方（SGW 透传头）解析后传入，不信任请求体/查询参数中的账号。
 *
 * @author hwyz_leo
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MessageMobileAppService {

    private static final String RECORD_NOT_FOUND = "记录不存在";

    private final MessageCategoryRepository messageCategoryRepository;
    private final MessageRecipientRepository messageRecipientRepository;
    private final AnnouncementMaterializer announcementMaterializer;
    private final MessageProperties messageProperties;
    private final Clock clock;

    /**
     * 分类列表（含未读数）。
     *
     * @param accountId 账号
     * @return 分类列表
     */
    @Transactional(rollbackFor = Exception.class)
    public List<MessageCategoryResult> categories(String accountId) {
        announcementMaterializer.materialize(accountId);
        Instant now = clock.instant();
        Map<String, Long> unread = new HashMap<>();
        for (MessageUnreadCount count : messageRecipientRepository.countUnreadByCategory(accountId, now)) {
            unread.put(count.getCode(), count.getCount());
        }
        List<MessageCategoryDo> categories = messageCategoryRepository.listValid();
        List<MessageCategoryResult> results = new ArrayList<>(categories.size());
        for (MessageCategoryDo category : categories) {
            results.add(MessageCategoryResult.builder()
                    .id(category.getId())
                    .code(category.getCode())
                    .name(category.getName())
                    .sort(category.getSort())
                    .unreadCount(unread.getOrDefault(category.getCode(), 0L))
                    .build());
        }
        return results;
    }

    /**
     * 游标分页查询消息（按 publishTime 倒序）。
     *
     * @param accountId    账号
     * @param cursor       游标
     * @param pageSize     页大小
     * @param categoryCode 分类代码（可空）
     * @return 分页结果
     */
    @Transactional(rollbackFor = Exception.class)
    public MessageInboxPageResult page(String accountId, String cursor, Integer pageSize, String categoryCode) {
        announcementMaterializer.materialize(accountId);
        int size = resolvePageSize(pageSize);
        MessageCursor decoded = MessageCursor.decode(cursor);
        Instant now = clock.instant();
        List<MessageInboxItemDo> list = messageRecipientRepository.pageInbox(accountId, categoryCode,
                decoded == null ? null : decoded.getPublishTime(),
                decoded == null ? null : decoded.getId(), now, size + 1);
        boolean hasMore = list.size() > size;
        List<MessageInboxItemDo> pageItems = hasMore ? list.subList(0, size) : list;
        List<MessageInboxItemResult> items = new ArrayList<>(pageItems.size());
        for (MessageInboxItemDo item : pageItems) {
            items.add(toItemResult(item));
        }
        String nextCursor = null;
        if (hasMore && !pageItems.isEmpty()) {
            MessageInboxItemDo last = pageItems.get(pageItems.size() - 1);
            MessageCursor next = MessageCursor.of(last.getPublishTime(), last.getMessageId());
            nextCursor = next == null ? null : next.encode();
        }
        return MessageInboxPageResult.builder().items(items).nextCursor(nextCursor).build();
    }

    /**
     * 未读数：总数与各分类未读数。
     *
     * @param accountId 账号
     * @return 未读数
     */
    @Transactional(rollbackFor = Exception.class)
    public MessageUnreadResult unreadCount(String accountId) {
        announcementMaterializer.materialize(accountId);
        Instant now = clock.instant();
        long total = messageRecipientRepository.countUnread(accountId, null, now);
        List<MessageUnreadCategoryResult> categories = new ArrayList<>();
        for (MessageUnreadCount count : messageRecipientRepository.countUnreadByCategory(accountId, now)) {
            categories.add(MessageUnreadCategoryResult.builder()
                    .code(count.getCode())
                    .count(count.getCount())
                    .build());
        }
        return MessageUnreadResult.builder().total(total).categories(categories).build();
    }

    /**
     * 消息详情（默认不标记已读）。
     *
     * @param accountId 账号
     * @param messageId 消息 id
     * @return 详情
     */
    public MessageInboxItemResult detail(String accountId, Long messageId) {
        return toItemResult(requireItem(accountId, messageId));
    }

    /**
     * 单条已读（幂等）。
     *
     * @param accountId 账号
     * @param messageId 消息 id
     * @return 是否处理成功
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean read(String accountId, Long messageId) {
        MessageInboxItemDo item = requireItem(accountId, messageId);
        messageRecipientRepository.markRead(accountId, item.getId(), clock.instant());
        return true;
    }

    /**
     * 全部已读（可带分类）。
     *
     * @param accountId    账号
     * @param categoryCode 分类代码（可空）
     * @return 影响行数
     */
    @Transactional(rollbackFor = Exception.class)
    public int readAll(String accountId, String categoryCode) {
        return messageRecipientRepository.markAllRead(accountId, categoryCode, clock.instant());
    }

    /**
     * 逻辑删除本账号收件箱记录（不删除消息主体）。
     *
     * @param accountId 账号
     * @param messageId 消息 id
     * @return 是否处理成功
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean delete(String accountId, Long messageId) {
        MessageInboxItemDo item = requireItem(accountId, messageId);
        messageRecipientRepository.logicalDelete(accountId, item.getId(), clock.instant());
        return true;
    }

    private MessageInboxItemDo requireItem(String accountId, Long messageId) {
        if (accountId == null || accountId.isBlank()) {
            // 防御：可信身份由 adapter 层从框架安全上下文解析，走到这里说明透传链路异常（系统错误，非 401）
            throw new MobileIdentityUnavailableException("缺少可信身份标识");
        }
        if (messageId == null || messageId <= 0) {
            throw invalid("id 非法: " + messageId);
        }
        Instant now = clock.instant();
        return messageRecipientRepository.findInboxItemByMessageId(accountId, messageId, now)
                .orElseThrow(() -> new BusinessException(CommonErrorCode.RESOURCE_NOT_FOUND, RECORD_NOT_FOUND));
    }

    private int resolvePageSize(Integer pageSize) {
        int max = Math.max(messageProperties.getMobile().getMaxPageSize(), 1);
        if (pageSize == null || pageSize <= 0) {
            return Math.min(Math.max(messageProperties.getMobile().getDefaultPageSize(), 1), max);
        }
        return Math.min(pageSize, max);
    }

    private MessageInboxItemResult toItemResult(MessageInboxItemDo item) {
        return MessageInboxItemResult.builder()
                .id(item.getId())
                .messageId(item.getMessageId())
                .categoryCode(item.getCategoryCode())
                .categoryName(item.getCategoryName())
                .title(item.getTitle())
                .content(item.getContent())
                .publishTime(item.getPublishTime())
                .read(item.getReadTime() != null)
                .deepLink(item.getDeepLink())
                .bizParams(item.getBizParams())
                .build();
    }

    private static BusinessException invalid(String detail) {
        return new BusinessException(UmrErrorCode.INVALID_PARAM, detail);
    }

}
