package net.hwyz.iov.cloud.edd.umr.service.domain.repository;

import net.hwyz.iov.cloud.edd.umr.service.domain.model.MessageDo;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.AnnouncementCandidate;
import net.hwyz.iov.cloud.edd.umr.service.domain.query.MessageQuery;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * 消息主体领域仓库接口。
 *
 * @author hwyz_leo
 */
public interface MessageRepository {

    /**
     * 新增消息主体（回填主键）。
     *
     * @param message 消息
     * @return 主键
     */
    Long insert(MessageDo message);

    /**
     * 使用 row_version 乐观锁更新草稿（仅 DRAFT 且 row_valid=1）。
     *
     * @param message 消息
     * @return 是否成功
     */
    boolean updateDraft(MessageDo message);

    /**
     * 发布（CAS：id + row_version + DRAFT）。
     *
     * @param id          主键
     * @param rowVersion  记录版本
     * @param publishTime 发布时间
     * @param expireTime  过期时间
     * @param modifyBy    操作员
     * @return 是否成功
     */
    boolean publish(Long id, int rowVersion, Instant publishTime, Instant expireTime, String modifyBy);

    /**
     * 撤回（CAS：id + row_version + PUBLISHED）。
     *
     * @param id         主键
     * @param rowVersion 记录版本
     * @param revokeTime 撤回时间
     * @param modifyBy   操作员
     * @return 是否成功
     */
    boolean revoke(Long id, int rowVersion, Instant revokeTime, String modifyBy);

    /**
     * 批量逻辑删除草稿（仅 DRAFT）。
     *
     * @param ids      主键列表
     * @param modifyBy 操作员
     * @return 影响行数
     */
    int deleteDraftByIds(List<Long> ids, String modifyBy);

    /**
     * 按主键查询（含逻辑删除记录）。
     *
     * @param id 主键
     * @return 消息
     */
    Optional<MessageDo> getById(Long id);

    /**
     * 物理分页查询（依赖 PageHelper startPage）。
     *
     * @param query 查询条件
     * @return 消息列表
     */
    List<MessageDo> page(MessageQuery query);

    /**
     * 判断分类是否仍被有效消息引用。
     *
     * @param categoryCode 分类代码
     * @return true 表示被引用
     */
    boolean existsActiveByCategoryCode(String categoryCode);

    /**
     * 按业务幂等键查询（bizKey + templateCode）。
     *
     * @param bizKey       调用方业务键
     * @param templateCode 模板代码
     * @return 消息
     */
    Optional<MessageDo> getByBizKey(String bizKey, String templateCode);

    /**
     * 查询待物化的全员公告（publish_time > watermark 且对 APP 可见）。
     *
     * @param watermark 账号水位
     * @param now       当前时间
     * @param limit     单次上限
     * @return 候选列表（publish_time 升序）
     */
    List<AnnouncementCandidate> findAnnouncements(Instant watermark, Instant now, int limit);

    /**
     * 查询到期消息主键（expire_time <= cutoff）。
     *
     * @param cutoff 截止时间
     * @param limit  批量大小
     * @return 主键列表
     */
    List<Long> findExpiredIds(Instant cutoff, int limit);

    /**
     * 统计到期消息数。
     *
     * @param cutoff 截止时间
     * @return 数量
     */
    long countExpired(Instant cutoff);

    /**
     * 按主键批量物理删除。
     *
     * @param ids 主键列表
     * @return 影响行数
     */
    int deleteByIds(List<Long> ids);

}
