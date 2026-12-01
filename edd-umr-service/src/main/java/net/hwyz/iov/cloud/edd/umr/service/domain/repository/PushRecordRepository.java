package net.hwyz.iov.cloud.edd.umr.service.domain.repository;

import net.hwyz.iov.cloud.edd.umr.service.domain.model.PushRecordDo;
import net.hwyz.iov.cloud.edd.umr.service.domain.query.PushRecordQuery;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * 推送投递记录领域仓库接口。
 *
 * @author hwyz_leo
 */
public interface PushRecordRepository {

    /**
     * 原子幂等插入（唯一键冲突时返回 false，不修改既有记录）。
     *
     * @param record 投递记录
     * @return true 表示首次插入成功
     */
    boolean insertIfAbsent(PushRecordDo record);

    /**
     * 根据幂等键查询。
     *
     * @param operationId      业务幂等键1
     * @param eventType        业务幂等键2
     * @param targetAccountId  业务幂等键3
     * @return 既有记录
     */
    Optional<PushRecordDo> getByIdempotentKey(String operationId, String eventType, String targetAccountId);

    /**
     * 根据主键查询。
     *
     * @param id 主键
     * @return 记录
     */
    Optional<PushRecordDo> getById(Long id);

    /**
     * 标记为 SENT（CAS：id + PENDING + row_version）。
     *
     * @param id            主键
     * @param rowVersion    记录版本
     * @param externalCode  外部结果码
     * @param externalMsgId 外部消息标识
     * @param sentTime      成功时间
     * @param finishTime    终态时间
     * @return 是否迁移成功
     */
    boolean markSent(Long id, int rowVersion, String externalCode, String externalMsgId,
                     Instant sentTime, Instant finishTime);

    /**
     * 标记为 FAILED（CAS：id + PENDING + row_version）。
     *
     * @param id           主键
     * @param rowVersion   记录版本
     * @param externalCode 外部结果码
     * @param failReason   稳定失败原因
     * @param finishTime   终态时间
     * @return 是否迁移成功
     */
    boolean markFailed(Long id, int rowVersion, String externalCode, String failReason, Instant finishTime);

    /**
     * 安排重试（CAS：id + PENDING + row_version）。
     *
     * @param id            主键
     * @param rowVersion    记录版本
     * @param retryCount    当前已发起重试次数
     * @param nextRetryTime 下次重试时间
     * @param externalCode  外部结果码
     * @param failReason    稳定失败原因
     * @return 是否更新成功
     */
    boolean scheduleRetry(Long id, int rowVersion, int retryCount, Instant nextRetryTime,
                          String externalCode, String failReason);

    /**
     * CAS 抢占重试（id + PENDING + row_version + next_retry_time 到期）。
     *
     * @param id         主键
     * @param rowVersion 记录版本
     * @param now        当前时间
     * @return 是否抢占成功
     */
    boolean claimRetry(Long id, int rowVersion, Instant now);

    /**
     * 扫描到期可重试记录。
     *
     * @param now   当前时间
     * @param limit 批量大小
     * @return 记录列表
     */
    List<PushRecordDo> findDueRetries(Instant now, int limit);

    /**
     * 查询到期记录主键。
     *
     * @param now   当前时间
     * @param limit 批量大小
     * @return 主键列表
     */
    List<Long> findExpiredIds(Instant now, int limit);

    /**
     * 统计到期记录数。
     *
     * @param now 当前时间
     * @return 数量
     */
    long countExpired(Instant now);

    /**
     * 按主键批量物理删除。
     *
     * @param ids 主键列表
     * @return 影响行数
     */
    int deleteByIds(List<Long> ids);

    /**
     * 判断模板代码是否被投递记录引用。
     *
     * @param templateCode 模板代码
     * @return true 表示被引用
     */
    boolean existsByTemplateCode(String templateCode);

    /**
     * 物理分页查询（依赖 PageHelper startPage）。
     *
     * @param query 查询条件
     * @return 记录列表；分页信息保留在返回值中
     */
    List<PushRecordDo> page(PushRecordQuery query);

}
