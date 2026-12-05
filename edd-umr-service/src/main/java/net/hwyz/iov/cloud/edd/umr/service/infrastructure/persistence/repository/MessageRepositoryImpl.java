package net.hwyz.iov.cloud.edd.umr.service.infrastructure.persistence.repository;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.pagehelper.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.MessageDo;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.AnnouncementCandidate;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.MessageSource;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.MessageState;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.MessageTargetType;
import net.hwyz.iov.cloud.edd.umr.service.domain.query.MessageQuery;
import net.hwyz.iov.cloud.edd.umr.service.domain.repository.MessageRepository;
import net.hwyz.iov.cloud.edd.umr.service.infrastructure.persistence.mapper.MessageMapper;
import net.hwyz.iov.cloud.edd.umr.service.infrastructure.persistence.po.AnnouncementCandidatePo;
import net.hwyz.iov.cloud.edd.umr.service.infrastructure.persistence.po.MessagePo;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * 消息主体领域仓库实现。
 *
 * @author hwyz_leo
 */
@Slf4j
@Repository
@RequiredArgsConstructor
public class MessageRepositoryImpl implements MessageRepository {

    private static final TypeReference<List<String>> STRING_LIST = new TypeReference<>() {
    };
    private static final TypeReference<Map<String, Object>> OBJECT_MAP = new TypeReference<>() {
    };

    private final MessageMapper messageMapper;
    private final ObjectMapper objectMapper;

    @Override
    public Long insert(MessageDo message) {
        MessagePo po = toPo(message);
        int rows = messageMapper.insertMessage(po);
        if (rows > 0 && po.getId() != null) {
            message.setId(po.getId());
            return po.getId();
        }
        return null;
    }

    @Override
    public boolean updateDraft(MessageDo message) {
        MessagePo po = toPo(message);
        po.setId(message.getId());
        po.setRowVersion(message.getRowVersion());
        return messageMapper.updateDraftWithVersion(po) > 0;
    }

    @Override
    public boolean publish(Long id, int rowVersion, Instant publishTime, Instant expireTime, String modifyBy) {
        return messageMapper.publish(id, rowVersion, toDate(publishTime), toDate(expireTime), modifyBy) > 0;
    }

    @Override
    public boolean revoke(Long id, int rowVersion, Instant revokeTime, String modifyBy) {
        return messageMapper.revoke(id, rowVersion, toDate(revokeTime), modifyBy) > 0;
    }

    @Override
    public int deleteDraftByIds(List<Long> ids, String modifyBy) {
        if (ids == null || ids.isEmpty()) {
            return 0;
        }
        return messageMapper.logicalDeleteDraftByIds(ids, modifyBy);
    }

    @Override
    public Optional<MessageDo> getById(Long id) {
        if (id == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(messageMapper.selectPoById(id)).map(this::toDomain);
    }

    @Override
    public List<MessageDo> page(MessageQuery query) {
        return toDomainPage(messageMapper.selectPageByQuery(query));
    }

    @Override
    public boolean existsActiveByCategoryCode(String categoryCode) {
        return messageMapper.countActiveByCategoryCode(categoryCode) > 0;
    }

    @Override
    public Optional<MessageDo> getByBizKey(String bizKey, String templateCode) {
        return Optional.ofNullable(messageMapper.selectByBizKey(bizKey, templateCode)).map(this::toDomain);
    }

    @Override
    public List<AnnouncementCandidate> findAnnouncements(Instant watermark, Instant now, int limit) {
        List<AnnouncementCandidatePo> poList = messageMapper.selectAnnouncements(toDate(watermark), toDate(now), limit);
        List<AnnouncementCandidate> result = new ArrayList<>(poList.size());
        for (AnnouncementCandidatePo po : poList) {
            result.add(AnnouncementCandidate.builder()
                    .messageId(po.getMessageId())
                    .publishTime(toInstant(po.getPublishTime()))
                    .build());
        }
        return result;
    }

    @Override
    public List<Long> findExpiredIds(Instant cutoff, int limit) {
        return messageMapper.selectExpiredIds(toDate(cutoff), limit);
    }

    @Override
    public long countExpired(Instant cutoff) {
        return messageMapper.countExpired(toDate(cutoff));
    }

    @Override
    public int deleteByIds(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return 0;
        }
        return messageMapper.deleteByIds(ids);
    }

    private List<MessageDo> toDomainPage(List<MessagePo> poList) {
        List<MessageDo> result = new ArrayList<>(poList.size());
        for (MessagePo po : poList) {
            result.add(toDomain(po));
        }
        if (poList instanceof Page<?> page) {
            Page<MessageDo> domainPage = new Page<>(page.getPageNum(), page.getPageSize(), page.isCount());
            domainPage.setTotal(page.getTotal());
            domainPage.addAll(result);
            return domainPage;
        }
        return result;
    }

    private MessagePo toPo(MessageDo message) {
        return MessagePo.builder()
                .categoryCode(message.getCategoryCode())
                .title(message.getTitle())
                .content(message.getContent())
                .templateCode(message.getTemplateCode())
                .source(message.getSource() == null ? null : message.getSource().name())
                .targetType(message.getTargetType() == null ? null : message.getTargetType().name())
                .targetAccountIds(writeJson(message.getTargetAccountIds()))
                .deepLink(message.getDeepLink())
                .bizParams(writeJson(message.getBizParams()))
                .bizKey(message.getBizKey())
                .messageState(message.getMessageState() == null ? null : message.getMessageState().name())
                .publishTime(toDate(message.getPublishTime()))
                .revokeTime(toDate(message.getRevokeTime()))
                .expireTime(toDate(message.getExpireTime()))
                .pushEnabled(message.isPushEnabled())
                .pushTemplateCode(message.getPushTemplateCode())
                .rowVersion(message.getRowVersion())
                .rowValid(message.getRowValid())
                .description(null)
                .createTime(toDate(message.getCreateTime()))
                .createBy(message.getCreateBy())
                .modifyTime(toDate(message.getModifyTime()))
                .modifyBy(message.getModifyBy())
                .build();
    }

    private MessageDo toDomain(MessagePo po) {
        return MessageDo.builder()
                .id(po.getId())
                .categoryCode(po.getCategoryCode())
                .title(po.getTitle())
                .content(po.getContent())
                .templateCode(po.getTemplateCode())
                .source(MessageSource.of(po.getSource()))
                .targetType(MessageTargetType.of(po.getTargetType()))
                .targetAccountIds(readJson(po.getTargetAccountIds(), STRING_LIST))
                .deepLink(po.getDeepLink())
                .bizParams(readJson(po.getBizParams(), OBJECT_MAP))
                .bizKey(po.getBizKey())
                .messageState(MessageState.of(po.getMessageState()))
                .publishTime(toInstant(po.getPublishTime()))
                .revokeTime(toInstant(po.getRevokeTime()))
                .expireTime(toInstant(po.getExpireTime()))
                .pushEnabled(Boolean.TRUE.equals(po.getPushEnabled()))
                .pushTemplateCode(po.getPushTemplateCode())
                .rowVersion(po.getRowVersion())
                .rowValid(po.getRowValid())
                .createTime(toInstant(po.getCreateTime()))
                .createBy(po.getCreateBy())
                .modifyTime(toInstant(po.getModifyTime()))
                .modifyBy(po.getModifyBy())
                .build();
    }

    private String writeJson(Object value) {
        if (value == null) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception e) {
            throw new IllegalStateException("消息 JSON 序列化失败", e);
        }
    }

    private <T> T readJson(String value, TypeReference<T> type) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return objectMapper.readValue(value, type);
        } catch (Exception e) {
            log.warn("消息 JSON 解析失败 type={}", e.getClass().getSimpleName());
            return null;
        }
    }

    private static Date toDate(Instant instant) {
        return instant == null ? null : Date.from(instant);
    }

    private static Instant toInstant(Date date) {
        return date == null ? null : date.toInstant();
    }

}
