package net.hwyz.iov.cloud.edd.umr.service.infrastructure.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import net.hwyz.iov.cloud.edd.umr.service.domain.query.MessageRecordQuery;
import net.hwyz.iov.cloud.edd.umr.service.infrastructure.persistence.po.MessageInboxItemPo;
import net.hwyz.iov.cloud.edd.umr.service.infrastructure.persistence.po.MessageRecordItemPo;
import net.hwyz.iov.cloud.edd.umr.service.infrastructure.persistence.po.MessageRecipientPo;
import net.hwyz.iov.cloud.edd.umr.service.infrastructure.persistence.po.MessageUnreadCountPo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;

/**
 * 消息收件箱表 DAO。
 *
 * @author hwyz_leo
 */
@Mapper
public interface MessageRecipientMapper extends BaseMapper<MessageRecipientPo> {

    /**
     * 批量幂等插入（唯一键冲突忽略）。
     */
    int insertIgnoreBatch(@Param("list") List<MessageRecipientPo> list);

    /**
     * 判断账号是否已有该消息的收件箱记录。
     */
    long countByMessageIdAndAccountId(@Param("messageId") Long messageId,
                                      @Param("accountId") String accountId);

    /**
     * 账号消息列表（游标分页）。
     */
    List<MessageInboxItemPo> selectInboxPage(@Param("accountId") String accountId,
                                             @Param("categoryCode") String categoryCode,
                                             @Param("cursorTime") Date cursorTime,
                                             @Param("cursorId") Long cursorId,
                                             @Param("now") Date now,
                                             @Param("limit") int limit);

    /**
     * 按消息主键查询账号视图。
     */
    MessageInboxItemPo selectInboxByMessageId(@Param("accountId") String accountId,
                                              @Param("messageId") Long messageId,
                                              @Param("now") Date now);

    /**
     * 统计账号未读数。
     */
    long countUnread(@Param("accountId") String accountId,
                     @Param("categoryCode") String categoryCode,
                     @Param("now") Date now);

    /**
     * 按分类统计未读数。
     */
    List<MessageUnreadCountPo> countUnreadByCategory(@Param("accountId") String accountId,
                                                     @Param("now") Date now);

    /**
     * 标记单条已读（幂等）。
     */
    int markRead(@Param("accountId") String accountId,
                 @Param("recipientId") Long recipientId,
                 @Param("now") Date now);

    /**
     * 全部已读（可带分类）。
     */
    int markAllRead(@Param("accountId") String accountId,
                    @Param("categoryCode") String categoryCode,
                    @Param("now") Date now);

    /**
     * 逻辑删除单条收件箱记录。
     */
    int logicalDelete(@Param("accountId") String accountId,
                      @Param("recipientId") Long recipientId,
                      @Param("now") Date now);

    /**
     * 回填关联投递记录 id。
     */
    int updatePushRecordId(@Param("recipientId") Long recipientId,
                           @Param("pushRecordId") Long pushRecordId);

    /**
     * MPT 发送记录物理分页。
     */
    List<MessageRecordItemPo> selectPageRecord(@Param("query") MessageRecordQuery query);

    /**
     * 清理孤儿收件箱记录。
     */
    int deleteOrphan(@Param("limit") int limit);

    /**
     * 统计孤儿收件箱记录数。
     */
    long countOrphan();

}
