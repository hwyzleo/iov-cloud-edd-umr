package net.hwyz.iov.cloud.edd.umr.service.infrastructure.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import net.hwyz.iov.cloud.edd.umr.service.infrastructure.persistence.po.MsgTemplatePo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 消息模板表 DAO。
 *
 * @author hwyz_leo
 * @since 2024-09-19
 */
@Mapper
public interface MsgTemplateMapper extends BaseMapper<MsgTemplatePo> {

    /**
     * 根据代码查询有效消息模板。
     *
     * @param code 消息模板代码
     * @return 消息模板
     */
    MsgTemplatePo selectPoByCode(@Param("code") String code);

    /**
     * 根据主键查询（包含逻辑删除记录）。
     *
     * @param id 主键
     * @return 消息模板
     */
    MsgTemplatePo selectPoByIdIncludingInvalid(@Param("id") Long id);

    /**
     * 根据主键批量查询有效记录。
     *
     * @param ids 主键列表
     * @return 消息模板列表
     */
    List<MsgTemplatePo> selectPoByIds(@Param("ids") List<Long> ids);

    /**
     * 物理分页查询（依赖 PageHelper）。
     *
     * @param code     模板代码
     * @param name     模板名称
     * @param type     模板类型
     * @param rowValid 是否有效
     * @return 消息模板列表
     */
    List<MsgTemplatePo> selectPageByQuery(@Param("code") String code,
                                          @Param("name") String name,
                                          @Param("type") String type,
                                          @Param("rowValid") Integer rowValid);

    /**
     * 新增模板。
     *
     * @param po 数据对象
     * @return 影响行数
     */
    int insertPo(MsgTemplatePo po);

    /**
     * 使用 row_version 乐观锁更新模板。
     *
     * @param po 数据对象（id/rowVersion 必填）
     * @return 影响行数
     */
    int updateWithVersion(MsgTemplatePo po);

    /**
     * 批量逻辑删除。
     *
     * @param ids      主键列表
     * @param modifyBy 修改者
     * @return 影响行数
     */
    int logicalDeleteByIds(@Param("ids") List<Long> ids, @Param("modifyBy") String modifyBy);

    /**
     * 统计模板代码占用数（包含逻辑删除记录）。
     *
     * @param code      模板代码
     * @param excludeId 排除的主键
     * @return 数量
     */
    int countByCodeExcludingId(@Param("code") String code, @Param("excludeId") Long excludeId);

}
