package net.hwyz.iov.cloud.edd.umr.service.domain.repository;

import net.hwyz.iov.cloud.edd.umr.service.domain.model.MessageCategoryDo;
import net.hwyz.iov.cloud.framework.common.domain.BaseRepository;

import java.util.List;
import java.util.Optional;

/**
 * 消息分类领域仓库接口。
 *
 * @author hwyz_leo
 */
public interface MessageCategoryRepository extends BaseRepository<Long, MessageCategoryDo> {

    /**
     * 新增分类。
     *
     * @param category 分类
     * @return 是否成功
     */
    boolean save(MessageCategoryDo category);

    /**
     * 使用 row_version 乐观锁更新分类（code 不可改）。
     *
     * @param category 分类
     * @return 是否成功
     */
    boolean update(MessageCategoryDo category);

    /**
     * 获取有效分类。
     *
     * @param id 主键
     * @return 分类
     */
    Optional<MessageCategoryDo> getById(Long id);

    /**
     * 按代码获取有效分类。
     *
     * @param code 分类代码
     * @return 分类
     */
    Optional<MessageCategoryDo> getByCode(String code);

    /**
     * 判断分类代码是否已被占用（包含逻辑删除记录）。
     *
     * @param code      分类代码
     * @param excludeId 排除主键（修改时传入）
     * @return true 表示已存在
     */
    boolean existsByCode(String code, Long excludeId);

    /**
     * 物理分页查询（依赖 PageHelper startPage）。
     *
     * @param code     分类代码（可空）
     * @param name     分类名称（可空）
     * @param rowValid 是否有效
     * @return 分类列表
     */
    List<MessageCategoryDo> page(String code, String name, Integer rowValid);

    /**
     * 查询全部有效分类（按 sort 升序）。
     *
     * @return 分类列表
     */
    List<MessageCategoryDo> listValid();

    /**
     * 按主键批量查询有效分类。
     *
     * @param ids 主键列表
     * @return 分类列表
     */
    List<MessageCategoryDo> getByIds(List<Long> ids);

    /**
     * 批量逻辑删除。
     *
     * @param ids      主键列表
     * @param modifyBy 修改者
     * @return 影响行数
     */
    int deleteByIds(List<Long> ids, String modifyBy);

}
