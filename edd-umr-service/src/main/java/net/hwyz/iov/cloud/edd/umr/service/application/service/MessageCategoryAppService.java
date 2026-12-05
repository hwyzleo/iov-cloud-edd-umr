package net.hwyz.iov.cloud.edd.umr.service.application.service;

import com.github.pagehelper.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.edd.umr.service.application.dto.cmd.MessageCategoryCmd;
import net.hwyz.iov.cloud.edd.umr.service.application.dto.result.MessageCategoryResult;
import net.hwyz.iov.cloud.edd.umr.service.domain.exception.UmrErrorCode;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.MessageCategoryDo;
import net.hwyz.iov.cloud.edd.umr.service.domain.repository.MessageCategoryRepository;
import net.hwyz.iov.cloud.edd.umr.service.domain.repository.MessageRepository;
import net.hwyz.iov.cloud.framework.common.bean.PageResult;
import net.hwyz.iov.cloud.framework.common.exception.BusinessException;
import net.hwyz.iov.cloud.framework.common.exception.CommonErrorCode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * MPT 消息分类管理应用服务。
 *
 * @author hwyz_leo
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MessageCategoryAppService {

    /** 分类代码规则（tb_message_category.code VARCHAR(32)） **/
    private static final Pattern CODE_PATTERN = Pattern.compile("^[A-Za-z][A-Za-z0-9_]{0,31}$");

    private final MessageCategoryRepository messageCategoryRepository;
    private final MessageRepository messageRepository;
    private final Clock clock;

    /**
     * 分页查询分类（数据库物理分页）。
     *
     * @param code     分类代码（可空）
     * @param name     分类名称（可空）
     * @param rowValid 是否有效
     * @return 分页结果
     */
    public PageResult<MessageCategoryResult> page(String code, String name, Integer rowValid) {
        List<MessageCategoryDo> list = messageCategoryRepository.page(code, name, rowValid);
        List<MessageCategoryResult> items = new ArrayList<>(list.size());
        for (MessageCategoryDo category : list) {
            items.add(toResult(category));
        }
        PageResult<MessageCategoryResult> result = new PageResult<>();
        result.setItems(items);
        if (list instanceof Page<?> page) {
            result.setTotal(page.getTotal());
            result.setPage(page.getPageNum());
            result.setSize(page.getPageSize());
        } else {
            result.setTotal(items.size());
            result.setPage(1);
            result.setSize(items.size());
        }
        return result;
    }

    /**
     * 分类详情。
     *
     * @param id 主键
     * @return 分类
     */
    public MessageCategoryResult get(Long id) {
        return toResult(requireCategory(id));
    }

    /**
     * 新增分类。
     *
     * @param cmd 新增命令
     * @return 主键
     */
    @Transactional(rollbackFor = Exception.class)
    public Long create(MessageCategoryCmd cmd) {
        validate(cmd, true);
        if (messageCategoryRepository.existsByCode(cmd.getCode(), null)) {
            throw invalid("分类代码已存在: " + cmd.getCode());
        }
        Instant now = clock.instant();
        MessageCategoryDo category = MessageCategoryDo.builder()
                .code(cmd.getCode())
                .name(cmd.getName())
                .sort(cmd.getSort() == null ? 0 : cmd.getSort())
                .description(cmd.getDescription())
                .rowVersion(1)
                .rowValid(true)
                .createTime(now)
                .createBy(cmd.getOperator())
                .modifyTime(now)
                .modifyBy(cmd.getOperator())
                .build();
        if (!messageCategoryRepository.save(category)) {
            throw invalid("分类新增失败");
        }
        return category.getId();
    }

    /**
     * 修改分类（code 不可改，row_version 乐观锁）。
     *
     * @param cmd 修改命令
     * @return 影响行数
     */
    @Transactional(rollbackFor = Exception.class)
    public int update(MessageCategoryCmd cmd) {
        if (cmd == null || cmd.getId() == null || cmd.getRowVersion() == null) {
            throw invalid("修改分类必须提供 id 与 rowVersion");
        }
        MessageCategoryDo existing = requireCategory(cmd.getId());
        if (cmd.getCode() != null && !cmd.getCode().equals(existing.getCode())) {
            throw invalid("分类代码不可修改: " + existing.getCode());
        }
        validate(cmd, false);
        existing.setName(cmd.getName());
        existing.setSort(cmd.getSort() == null ? 0 : cmd.getSort());
        existing.setDescription(cmd.getDescription());
        existing.setRowVersion(cmd.getRowVersion());
        existing.setModifyBy(cmd.getOperator());
        existing.setModifyTime(clock.instant());
        if (!messageCategoryRepository.update(existing)) {
            throw invalid("分类修改失败：版本冲突或记录不存在");
        }
        return 1;
    }

    /**
     * 批量逻辑删除（引用保护）。
     *
     * @param ids      主键数组
     * @param operator 操作员
     * @return 影响行数
     */
    @Transactional(rollbackFor = Exception.class)
    public int delete(Long[] ids, String operator) {
        if (ids == null || ids.length == 0) {
            throw invalid("删除分类必须提供 id");
        }
        List<Long> idList = List.of(ids);
        List<MessageCategoryDo> categories = messageCategoryRepository.getByIds(idList);
        if (categories.isEmpty()) {
            throw new BusinessException(CommonErrorCode.RESOURCE_NOT_FOUND, "分类不存在");
        }
        for (MessageCategoryDo category : categories) {
            if (messageRepository.existsActiveByCategoryCode(category.getCode())) {
                throw invalid("分类[" + category.getCode() + "]仍被消息引用，禁止删除");
            }
        }
        return messageCategoryRepository.deleteByIds(idList, operator);
    }

    private MessageCategoryDo requireCategory(Long id) {
        if (id == null || id <= 0) {
            throw invalid("id 非法: " + id);
        }
        return messageCategoryRepository.getById(id)
                .orElseThrow(() -> new BusinessException(CommonErrorCode.RESOURCE_NOT_FOUND, "分类不存在"));
    }

    private void validate(MessageCategoryCmd cmd, boolean requireCode) {
        if (cmd == null) {
            throw invalid("请求不能为空");
        }
        if (requireCode) {
            if (cmd.getCode() == null || cmd.getCode().isBlank()) {
                throw invalid("分类代码不能为空");
            }
            if (!CODE_PATTERN.matcher(cmd.getCode()).matches()) {
                throw invalid("分类代码仅允许字母开头的字母/数字/下划线，长度不超过 32: " + cmd.getCode());
            }
        }
        if (cmd.getName() == null || cmd.getName().isBlank()) {
            throw invalid("分类名称不能为空");
        }
        if (cmd.getName().length() > 64) {
            throw invalid("分类名称长度不能超过 64");
        }
        if (cmd.getDescription() != null && cmd.getDescription().length() > 255) {
            throw invalid("备注长度不能超过 255");
        }
    }

    private MessageCategoryResult toResult(MessageCategoryDo category) {
        return MessageCategoryResult.builder()
                .id(category.getId())
                .code(category.getCode())
                .name(category.getName())
                .sort(category.getSort())
                .description(category.getDescription())
                .rowVersion(category.getRowVersion())
                .rowValid(category.getRowValid())
                .createTime(category.getCreateTime())
                .modifyTime(category.getModifyTime())
                .build();
    }

    private static BusinessException invalid(String detail) {
        return new BusinessException(UmrErrorCode.INVALID_PARAM, detail);
    }

}
