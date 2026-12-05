package net.hwyz.iov.cloud.edd.umr.service.infrastructure.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import net.hwyz.iov.cloud.edd.umr.service.domain.query.MessageQuery;
import net.hwyz.iov.cloud.edd.umr.service.infrastructure.persistence.po.AnnouncementCandidatePo;
import net.hwyz.iov.cloud.edd.umr.service.infrastructure.persistence.po.MessagePo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;

/**
 * 消息主体表 DAO。
 *
 * @author hwyz_leo
 */
@Mapper
public interface MessageMapper extends BaseMapper<MessagePo> {

    /**
     * 新增消息主体（回填主键）。
     */
    int insertMessage(MessagePo po);

    /**
     * 使用 row_version 乐观锁更新草稿。
     */
    int updateDraftWithVersion(MessagePo po);

    /**
     * 发布（CAS：DRAFT）。
     */
    int publish(@Param("id") Long id,
                @Param("rowVersion") int rowVersion,
                @Param("publishTime") Date publishTime,
                @Param("expireTime") Date expireTime,
                @Param("modifyBy") String modifyBy);

    /**
     * 撤回（CAS：PUBLISHED）。
     */
    int revoke(@Param("id") Long id,
               @Param("rowVersion") int rowVersion,
               @Param("revokeTime") Date revokeTime,
               @Param("modifyBy") String modifyBy);

    /**
     * 批量逻辑删除草稿。
     */
    int logicalDeleteDraftByIds(@Param("ids") List<Long> ids, @Param("modifyBy") String modifyBy);

    /**
     * 按主键查询（含逻辑删除记录）。
     */
    MessagePo selectPoById(@Param("id") Long id);

    /**
     * 物理分页查询。
     */
    List<MessagePo> selectPageByQuery(@Param("query") MessageQuery query);

    /**
     * 统计分类被有效消息引用数。
     */
    long countActiveByCategoryCode(@Param("categoryCode") String categoryCode);

    /**
     * 按业务幂等键查询。
     */
    MessagePo selectByBizKey(@Param("bizKey") String bizKey, @Param("templateCode") String templateCode);

    /**
     * 查询待物化的全员公告。
     */
    List<AnnouncementCandidatePo> selectAnnouncements(@Param("watermark") Date watermark,
                                                      @Param("now") Date now,
                                                      @Param("limit") int limit);

    /**
     * 查询到期消息主键。
     */
    List<Long> selectExpiredIds(@Param("cutoff") Date cutoff, @Param("limit") int limit);

    /**
     * 统计到期消息数。
     */
    long countExpired(@Param("cutoff") Date cutoff);

    /**
     * 按主键批量物理删除。
     */
    int deleteByIds(@Param("ids") List<Long> ids);

}
