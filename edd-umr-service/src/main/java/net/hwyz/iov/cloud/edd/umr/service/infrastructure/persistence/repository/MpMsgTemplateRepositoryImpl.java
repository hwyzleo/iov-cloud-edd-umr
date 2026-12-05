package net.hwyz.iov.cloud.edd.umr.service.infrastructure.persistence.repository;

import cn.hutool.core.lang.TypeReference;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.github.pagehelper.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.MpMsgTemplateDo;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.MessageVo;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.NotificationVo;
import net.hwyz.iov.cloud.edd.umr.service.domain.repository.MpMsgTemplateRepository;
import net.hwyz.iov.cloud.edd.umr.service.infrastructure.persistence.mapper.MsgTemplateMapper;
import net.hwyz.iov.cloud.edd.umr.service.infrastructure.persistence.po.MsgTemplatePo;
import net.hwyz.iov.cloud.framework.common.domain.AbstractRepository;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * 手机消息模板领域仓库接口实现类。
 *
 * @author hwyz_leo
 */
@Slf4j
@Repository
@RequiredArgsConstructor
public class MpMsgTemplateRepositoryImpl extends AbstractRepository<Long, MpMsgTemplateDo>
        implements MpMsgTemplateRepository {

    /**
     * 手机端模板类型：与历史模板数据 tb_msg_template.type 保持一致
     */
    private static final String MP_TEMPLATE_TYPE = "MP";

    private final MsgTemplateMapper msgTemplateMapper;

    @Override
    public Optional<MpMsgTemplateDo> getById(Long id) {
        if (id == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(msgTemplateMapper.selectPoByIdIncludingInvalid(id)).map(this::toDomain);
    }

    @Override
    public Optional<MpMsgTemplateDo> getByCode(String code) {
        if (StrUtil.isBlank(code)) {
            return Optional.empty();
        }
        MsgTemplatePo po = msgTemplateMapper.selectPoByCode(code);
        if (po == null || !MP_TEMPLATE_TYPE.equals(po.getType()) || StrUtil.isBlank(po.getMsgConfig())) {
            return Optional.empty();
        }
        return Optional.of(toDomain(po));
    }

    @Override
    public Optional<MpMsgTemplateDo> getByCodeAndType(String code, String type) {
        if (StrUtil.isBlank(code) || StrUtil.isBlank(type)) {
            return Optional.empty();
        }
        MsgTemplatePo po = msgTemplateMapper.selectPoByCode(code);
        if (po == null || !type.equals(po.getType()) || StrUtil.isBlank(po.getMsgConfig())) {
            return Optional.empty();
        }
        return Optional.of(toDomain(po));
    }

    @Override
    public boolean save(MpMsgTemplateDo template) {
        MsgTemplatePo po = toNewPo(template);
        int rows = msgTemplateMapper.insertPo(po);
        if (rows > 0) {
            template.statePersistent(po.getId());
            return true;
        }
        return false;
    }

    @Override
    public boolean update(MpMsgTemplateDo template) {
        MsgTemplatePo po = MsgTemplatePo.builder()
                .id(template.getId())
                .name(template.getName())
                .code(template.getCode())
                .type(template.getType() == null ? MP_TEMPLATE_TYPE : template.getType())
                .msgTitle(template.getMsgTitle())
                .msgContent(template.getMsgContent())
                .msgConfig(template.getMsgConfig())
                .description(template.getDescription())
                .rowVersion(template.getRowVersion())
                .modifyBy(template.getModifyBy())
                .build();
        int rows = msgTemplateMapper.updateWithVersion(po);
        if (rows > 0) {
            template.statePersistent(template.getId());
            return true;
        }
        return false;
    }

    @Override
    public boolean existsByCode(String code, Long excludeId) {
        return msgTemplateMapper.countByCodeExcludingId(code, excludeId) > 0;
    }

    @Override
    public List<MpMsgTemplateDo> page(String code, String name, String type, Integer rowValid) {
        List<MsgTemplatePo> poList = msgTemplateMapper.selectPageByQuery(code, name, type,
                rowValid == null ? 1 : rowValid);
        return toDomainPage(poList);
    }

    @Override
    public List<MpMsgTemplateDo> getByIds(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        return toDomainPage(msgTemplateMapper.selectPoByIds(ids));
    }

    @Override
    public int deleteByIds(List<Long> ids, String modifyBy) {
        if (ids == null || ids.isEmpty()) {
            return 0;
        }
        return msgTemplateMapper.logicalDeleteByIds(ids, modifyBy);
    }

    private MsgTemplatePo toNewPo(MpMsgTemplateDo template) {
        String msgTitle = template.getMsgTitle();
        String msgContent = template.getMsgContent();
        String msgConfig = template.getMsgConfig();
        Map<String, Object> config = new HashMap<>();
        if (StrUtil.isBlank(msgConfig)) {
            if (template.getNotification() != null) {
                config.put("isNotification", true);
                msgTitle = template.getNotification().getAlert();
            }
            if (template.getMessage() != null) {
                config.put("isMessage", true);
                msgTitle = template.getMessage().getTitle();
                msgContent = template.getMessage().getMsgContent();
            }
            msgConfig = JSONUtil.toJsonStr(config);
        }
        return MsgTemplatePo.builder()
                .name(template.getName())
                .code(template.getCode())
                .type(template.getType() == null ? MP_TEMPLATE_TYPE : template.getType())
                .msgTitle(msgTitle)
                .msgContent(msgContent)
                .msgConfig(msgConfig)
                .description(template.getDescription())
                .createBy(template.getModifyBy())
                .modifyBy(template.getModifyBy())
                .build();
    }

    private List<MpMsgTemplateDo> toDomainPage(List<MsgTemplatePo> poList) {
        List<MpMsgTemplateDo> result = new ArrayList<>(poList.size());
        for (MsgTemplatePo po : poList) {
            result.add(toDomain(po));
        }
        if (poList instanceof Page<?> page) {
            Page<MpMsgTemplateDo> domainPage = new Page<>(page.getPageNum(), page.getPageSize(), page.isCount());
            domainPage.setTotal(page.getTotal());
            domainPage.addAll(result);
            return domainPage;
        }
        return result;
    }

    private MpMsgTemplateDo toDomain(MsgTemplatePo po) {
        NotificationVo notification = null;
        MessageVo message = null;
        if (StrUtil.isNotBlank(po.getMsgConfig())) {
            try {
                JSONObject jsonObject = JSONUtil.parseObj(po.getMsgConfig());
                if (jsonObject.containsKey("isNotification") && jsonObject.getBool("isNotification")) {
                    notification = NotificationVo.builder()
                            .alert(po.getMsgTitle())
                            .build();
                }
                if (jsonObject.containsKey("isMessage") && jsonObject.getBool("isMessage")) {
                    Map<String, Object> extras = null;
                    if (jsonObject.containsKey("extras")) {
                        extras = jsonObject.getJSONObject("extras").toBean(new TypeReference<>() {
                        });
                    }
                    message = MessageVo.builder()
                            .title(po.getMsgTitle())
                            .msgContent(po.getMsgContent())
                            .extras(extras)
                            .build();
                }
            } catch (Exception e) {
                log.warn("模板[{}] msg_config 解析失败 type={}", po.getCode(), e.getClass().getSimpleName());
            }
        }
        MpMsgTemplateDo template = MpMsgTemplateDo.builder()
                .id(po.getId())
                .name(po.getName())
                .code(po.getCode())
                .type(po.getType())
                .msgTitle(po.getMsgTitle())
                .msgContent(po.getMsgContent())
                .msgConfig(po.getMsgConfig())
                .description(po.getDescription())
                .rowVersion(po.getRowVersion())
                .rowValid(po.getRowValid())
                .createTime(po.getCreateTime() == null ? null : po.getCreateTime().toInstant())
                .createBy(po.getCreateBy())
                .modifyTime(po.getModifyTime() == null ? null : po.getModifyTime().toInstant())
                .modifyBy(po.getModifyBy())
                .notification(notification)
                .message(message)
                .build();
        template.load();
        return template;
    }

}
