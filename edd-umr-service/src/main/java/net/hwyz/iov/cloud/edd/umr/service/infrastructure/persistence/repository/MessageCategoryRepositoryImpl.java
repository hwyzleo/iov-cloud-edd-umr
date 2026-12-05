package net.hwyz.iov.cloud.edd.umr.service.infrastructure.persistence.repository;

import com.github.pagehelper.Page;
import lombok.RequiredArgsConstructor;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.MessageCategoryDo;
import net.hwyz.iov.cloud.edd.umr.service.domain.repository.MessageCategoryRepository;
import net.hwyz.iov.cloud.edd.umr.service.infrastructure.persistence.mapper.MessageCategoryMapper;
import net.hwyz.iov.cloud.edd.umr.service.infrastructure.persistence.po.MessageCategoryPo;
import net.hwyz.iov.cloud.framework.common.domain.AbstractRepository;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Optional;

/**
 * 消息分类领域仓库实现。
 *
 * @author hwyz_leo
 */
@Repository
@RequiredArgsConstructor
public class MessageCategoryRepositoryImpl extends AbstractRepository<Long, MessageCategoryDo>
        implements MessageCategoryRepository {

    private final MessageCategoryMapper messageCategoryMapper;

    @Override
    public Optional<MessageCategoryDo> getById(Long id) {
        if (id == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(messageCategoryMapper.selectPoById(id)).map(this::toDomain);
    }

    @Override
    public Optional<MessageCategoryDo> getByCode(String code) {
        if (code == null || code.isBlank()) {
            return Optional.empty();
        }
        return Optional.ofNullable(messageCategoryMapper.selectPoByCode(code)).map(this::toDomain);
    }

    @Override
    public boolean save(MessageCategoryDo category) {
        MessageCategoryPo po = MessageCategoryPo.builder()
                .code(category.getCode())
                .name(category.getName())
                .sort(category.getSort() == null ? 0 : category.getSort())
                .description(category.getDescription())
                .createTime(toDate(category.getCreateTime()))
                .createBy(category.getCreateBy())
                .modifyTime(toDate(category.getModifyTime()))
                .modifyBy(category.getModifyBy())
                .build();
        int rows = messageCategoryMapper.insertPo(po);
        if (rows > 0 && po.getId() != null) {
            category.setId(po.getId());
            return true;
        }
        return false;
    }

    @Override
    public boolean update(MessageCategoryDo category) {
        MessageCategoryPo po = MessageCategoryPo.builder()
                .id(category.getId())
                .name(category.getName())
                .sort(category.getSort() == null ? 0 : category.getSort())
                .description(category.getDescription())
                .modifyBy(category.getModifyBy())
                .modifyTime(toDate(category.getModifyTime()))
                .rowVersion(category.getRowVersion())
                .build();
        return messageCategoryMapper.updateWithVersion(po) > 0;
    }

    @Override
    public boolean existsByCode(String code, Long excludeId) {
        return messageCategoryMapper.countByCodeExcludingId(code, excludeId) > 0;
    }

    @Override
    public List<MessageCategoryDo> page(String code, String name, Integer rowValid) {
        return toDomainPage(messageCategoryMapper.selectPageByQuery(code, name,
                rowValid == null ? 1 : rowValid));
    }

    @Override
    public List<MessageCategoryDo> listValid() {
        return toDomainPage(messageCategoryMapper.selectValidList());
    }

    @Override
    public List<MessageCategoryDo> getByIds(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        return toDomainPage(messageCategoryMapper.selectPoByIds(ids));
    }

    @Override
    public int deleteByIds(List<Long> ids, String modifyBy) {
        if (ids == null || ids.isEmpty()) {
            return 0;
        }
        return messageCategoryMapper.logicalDeleteByIds(ids, modifyBy);
    }

    private List<MessageCategoryDo> toDomainPage(List<MessageCategoryPo> poList) {
        List<MessageCategoryDo> result = new ArrayList<>(poList.size());
        for (MessageCategoryPo po : poList) {
            result.add(toDomain(po));
        }
        if (poList instanceof Page<?> page) {
            Page<MessageCategoryDo> domainPage = new Page<>(page.getPageNum(), page.getPageSize(), page.isCount());
            domainPage.setTotal(page.getTotal());
            domainPage.addAll(result);
            return domainPage;
        }
        return result;
    }

    private MessageCategoryDo toDomain(MessageCategoryPo po) {
        return MessageCategoryDo.builder()
                .id(po.getId())
                .code(po.getCode())
                .name(po.getName())
                .sort(po.getSort())
                .description(po.getDescription())
                .rowVersion(po.getRowVersion())
                .rowValid(po.getRowValid())
                .createTime(toInstant(po.getCreateTime()))
                .createBy(po.getCreateBy())
                .modifyTime(toInstant(po.getModifyTime()))
                .modifyBy(po.getModifyBy())
                .build();
    }

    private static Date toDate(java.time.Instant instant) {
        return instant == null ? null : Date.from(instant);
    }

    private static java.time.Instant toInstant(Date date) {
        return date == null ? null : date.toInstant();
    }

}
