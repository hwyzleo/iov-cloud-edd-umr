package net.hwyz.iov.cloud.edd.umr.service.infrastructure.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import net.hwyz.iov.cloud.edd.umr.service.domain.query.PushRecordQuery;
import net.hwyz.iov.cloud.edd.umr.service.infrastructure.persistence.po.PushRecordPo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;

/**
 * 推送投递记录表 DAO。
 *
 * @author hwyz_leo
 */
@Mapper
public interface PushRecordMapper extends BaseMapper<PushRecordPo> {

    /**
     * 原子幂等插入（唯一键冲突不修改记录）。
     *
     * @param po 数据对象
     * @return 1 表示插入成功；0 表示幂等冲突
     */
    int insertIfAbsent(PushRecordPo po);

    /**
     * 根据幂等键查询。
     */
    PushRecordPo selectByIdempotentKey(@Param("operationId") String operationId,
                                       @Param("eventType") String eventType,
                                       @Param("targetAccountId") String targetAccountId);

    /**
     * 根据主键查询。
     */
    PushRecordPo selectPoById(@Param("id") Long id);

    /**
     * CAS 标记 SENT。
     */
    int markSent(@Param("id") Long id,
                 @Param("rowVersion") int rowVersion,
                 @Param("externalCode") String externalCode,
                 @Param("externalMsgId") String externalMsgId,
                 @Param("sentTime") Date sentTime,
                 @Param("finishTime") Date finishTime);

    /**
     * CAS 标记 FAILED。
     */
    int markFailed(@Param("id") Long id,
                   @Param("rowVersion") int rowVersion,
                   @Param("externalCode") String externalCode,
                   @Param("failReason") String failReason,
                   @Param("finishTime") Date finishTime);

    /**
     * CAS 安排重试。
     */
    int scheduleRetry(@Param("id") Long id,
                      @Param("rowVersion") int rowVersion,
                      @Param("retryCount") int retryCount,
                      @Param("nextRetryTime") Date nextRetryTime,
                      @Param("externalCode") String externalCode,
                      @Param("failReason") String failReason);

    /**
     * CAS 抢占重试。
     */
    int claimRetry(@Param("id") Long id,
                   @Param("rowVersion") int rowVersion,
                   @Param("now") Date now);

    /**
     * 扫描到期可重试记录。
     */
    List<PushRecordPo> selectDueRetries(@Param("now") Date now, @Param("limit") int limit);

    /**
     * 查询到期记录主键。
     */
    List<Long> selectExpiredIds(@Param("now") Date now, @Param("limit") int limit);

    /**
     * 统计到期记录数。
     */
    long countExpired(@Param("now") Date now);

    /**
     * 按主键批量物理删除。
     */
    int deleteByIds(@Param("ids") List<Long> ids);

    /**
     * 统计模板被引用数。
     */
    long countByTemplateCode(@Param("templateCode") String templateCode);

    /**
     * 物理分页查询。
     */
    List<PushRecordPo> selectPageByQuery(@Param("query") PushRecordQuery query);

}
