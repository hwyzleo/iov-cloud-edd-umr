package net.hwyz.iov.cloud.edd.umr.service.domain.repository;

import net.hwyz.iov.cloud.edd.umr.service.domain.model.MpMsgTemplateDo;
import net.hwyz.iov.cloud.framework.common.domain.BaseRepository;

import java.util.List;
import java.util.Optional;

/**
 * 手机消息模板领域仓库接口。
 *
 * @author hwyz_leo
 */
public interface MpMsgTemplateRepository extends BaseRepository<Long, MpMsgTemplateDo> {

    /**
     * 根据模板代码获取有效手机消息模板领域对象（row_valid=1、type=MP、msg_config 非空）。
     *
     * @param code 模板代码
     * @return 手机消息模板领域对象
     */
    Optional<MpMsgTemplateDo> getByCode(String code);

    /**
     * 根据模板代码与类型获取有效模板（消息中心使用 type=MC）。
     *
     * @param code 模板代码
     * @param type 模板类型（MP/MC）
     * @return 模板
     */
    Optional<MpMsgTemplateDo> getByCodeAndType(String code, String type);

    /**
     * 新增模板。
     *
     * @param template 模板领域对象
     * @return 是否成功
     */
    boolean save(MpMsgTemplateDo template);

    /**
     * 使用 row_version 乐观锁更新模板。
     *
     * @param template 模板领域对象
     * @return 是否更新成功；false 表示版本冲突或记录不存在
     */
    boolean update(MpMsgTemplateDo template);

    /**
     * 判断模板代码是否已被占用（包含逻辑删除记录）。
     *
     * @param code      模板代码
     * @param excludeId 排除的主键（修改时传入）
     * @return true 表示已存在
     */
    boolean existsByCode(String code, Long excludeId);

    /**
     * 物理分页查询（依赖 PageHelper startPage）。
     *
     * @param code     模板代码（可空）
     * @param name     模板名称（可空）
     * @param type     模板类型（可空）
     * @param rowValid 是否有效（默认 1）
     * @return 模板列表；分页信息保留在返回值中
     */
    List<MpMsgTemplateDo> page(String code, String name, String type, Integer rowValid);

    /**
     * 根据主键批量查询（仅有效记录）。
     *
     * @param ids 主键列表
     * @return 模板列表
     */
    List<MpMsgTemplateDo> getByIds(List<Long> ids);

    /**
     * 批量逻辑删除。
     *
     * @param ids      主键列表
     * @param modifyBy 修改者
     * @return 影响行数
     */
    int deleteByIds(List<Long> ids, String modifyBy);

}
