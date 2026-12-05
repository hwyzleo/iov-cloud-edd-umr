package net.hwyz.iov.cloud.edd.umr.service.infrastructure.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import net.hwyz.iov.cloud.edd.umr.service.infrastructure.persistence.po.MessageCategoryPo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 消息分类表 DAO。
 *
 * @author hwyz_leo
 */
@Mapper
public interface MessageCategoryMapper extends BaseMapper<MessageCategoryPo> {

    /**
     * 新增分类（回填主键）。
     */
    int insertPo(MessageCategoryPo po);

    /**
     * 使用 row_version 乐观锁更新（code 不可改）。
     */
    int updateWithVersion(MessageCategoryPo po);

    /**
     * 按主键查询有效分类。
     */
    MessageCategoryPo selectPoById(@Param("id") Long id);

    /**
     * 按代码查询有效分类。
     */
    MessageCategoryPo selectPoByCode(@Param("code") String code);

    /**
     * 按主键批量查询有效分类。
     */
    List<MessageCategoryPo> selectPoByIds(@Param("ids") List<Long> ids);

    /**
     * 物理分页查询。
     */
    List<MessageCategoryPo> selectPageByQuery(@Param("code") String code,
                                              @Param("name") String name,
                                              @Param("rowValid") Integer rowValid);

    /**
     * 统计分类代码占用（包含逻辑删除记录）。
     */
    long countByCodeExcludingId(@Param("code") String code, @Param("excludeId") Long excludeId);

    /**
     * 批量逻辑删除。
     */
    int logicalDeleteByIds(@Param("ids") List<Long> ids, @Param("modifyBy") String modifyBy);

    /**
     * 查询全部有效分类（按 sort 升序）。
     */
    List<MessageCategoryPo> selectValidList();

}
