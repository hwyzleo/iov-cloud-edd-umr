package net.hwyz.iov.cloud.edd.umr.service.domain.repository;

import net.hwyz.iov.cloud.edd.umr.service.domain.model.MessageInboxItemDo;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.MessageRecipientDo;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.MessageRecordItemDo;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.MessageUnreadCount;
import net.hwyz.iov.cloud.edd.umr.service.domain.query.MessageRecordQuery;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * 消息收件箱领域仓库接口（含全员公告物化水位）。
 *
 * @author hwyz_leo
 */
public interface MessageRecipientRepository {

    /**
     * 批量幂等插入收件箱记录（唯一键冲突忽略）。
     *
     * @param recipients 收件箱记录
     * @return 实际插入行数
     */
    int insertIgnoreBatch(List<MessageRecipientDo> recipients);

    /**
     * 判断账号是否已有该消息的收件箱记录。
     *
     * @param messageId 消息主键
     * @param accountId 账号
     * @return true 表示已存在
     */
    boolean existsByMessageIdAndAccountId(Long messageId, String accountId);

    /**
     * 账号消息列表（游标分页，按 publish_time DESC, id DESC）。
     *
     * @param accountId    账号
     * @param categoryCode 分类代码（可空）
     * @param cursorTime   游标发布时间（可空）
     * @param cursorId     游标消息 id（可空）
     * @param now          当前时间
     * @param limit        查询条数（pageSize+1）
     * @return 列表视图
     */
    List<MessageInboxItemDo> pageInbox(String accountId, String categoryCode, Instant cursorTime,
                                       Long cursorId, Instant now, int limit);

    /**
     * 按消息主键查询账号视图。
     *
     * @param accountId 账号
     * @param messageId 消息主键
     * @param now       当前时间
     * @return 列表视图
     */
    Optional<MessageInboxItemDo> findInboxItemByMessageId(String accountId, Long messageId, Instant now);

    /**
     * 统计账号未读数。
     *
     * @param accountId    账号
     * @param categoryCode 分类代码（可空）
     * @param now          当前时间
     * @return 未读数
     */
    long countUnread(String accountId, String categoryCode, Instant now);

    /**
     * 按分类统计未读数（仅返回有未读的分类）。
     *
     * @param accountId 账号
     * @param now       当前时间
     * @return 分类未读数
     */
    List<MessageUnreadCount> countUnreadByCategory(String accountId, Instant now);

    /**
     * 标记单条已读（幂等：read_time 为空时才更新）。
     *
     * @param accountId   账号
     * @param recipientId 收件箱记录主键
     * @param now         当前时间
     * @return 是否更新
     */
    boolean markRead(String accountId, Long recipientId, Instant now);

    /**
     * 全部已读（可带分类）。
     *
     * @param accountId    账号
     * @param categoryCode 分类代码（可空）
     * @param now          当前时间
     * @return 影响行数
     */
    int markAllRead(String accountId, String categoryCode, Instant now);

    /**
     * 逻辑删除单条收件箱记录（仅本账号）。
     *
     * @param accountId   账号
     * @param recipientId 收件箱记录主键
     * @param now         当前时间
     * @return 是否更新
     */
    boolean logicalDelete(String accountId, Long recipientId, Instant now);

    /**
     * 回填关联投递记录 id。
     *
     * @param recipientId  收件箱记录主键
     * @param pushRecordId 投递记录主键
     * @return 是否更新
     */
    boolean updatePushRecordId(Long recipientId, Long pushRecordId);

    /**
     * 读取账号物化水位。
     *
     * @param accountId 账号
     * @return 水位（无记录返回空）
     */
    Optional<Instant> getWatermark(String accountId);

    /**
     * 更新账号物化水位（仅前进）。
     *
     * @param accountId 账号
     * @param watermark 水位
     * @param now       当前时间
     * @return 是否更新
     */
    boolean advanceWatermark(String accountId, Instant watermark, Instant now);

    /**
     * MPT 发送记录物理分页（依赖 PageHelper startPage）。
     *
     * @param query 查询条件
     * @return 记录视图
     */
    List<MessageRecordItemDo> pageRecord(MessageRecordQuery query);

    /**
     * 清理孤儿收件箱记录（消息主体已删除）。
     *
     * @param limit 单批上限
     * @return 删除行数
     */
    int deleteOrphan(int limit);

    /**
     * 统计孤儿收件箱记录数（dry-run）。
     *
     * @return 数量
     */
    long countOrphan();

}
