package net.hwyz.iov.cloud.edd.umr.service.infrastructure.persistence.repository;

import com.github.pagehelper.Page;
import lombok.RequiredArgsConstructor;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.PushRecordDo;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.PushState;
import net.hwyz.iov.cloud.edd.umr.service.domain.query.PushRecordQuery;
import net.hwyz.iov.cloud.edd.umr.service.domain.repository.PushRecordRepository;
import net.hwyz.iov.cloud.edd.umr.service.infrastructure.persistence.mapper.PushRecordMapper;
import net.hwyz.iov.cloud.edd.umr.service.infrastructure.persistence.po.PushRecordPo;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Optional;

/**
 * 推送投递记录领域仓库实现。
 *
 * @author hwyz_leo
 */
@Repository
@RequiredArgsConstructor
public class PushRecordRepositoryImpl implements PushRecordRepository {

    private final PushRecordMapper pushRecordMapper;

    @Override
    public boolean insertIfAbsent(PushRecordDo record) {
        if (pushRecordMapper.selectByIdempotentKey(record.getOperationId(), record.getEventType(),
                record.getTargetAccountId()) != null) {
            return false;
        }
        PushRecordPo po = toPo(record);
        try {
            int rows = pushRecordMapper.insertIfAbsent(po);
            if (rows > 0 && po.getId() != null) {
                record.setId(po.getId());
                return true;
            }
            return false;
        } catch (DuplicateKeyException e) {
            return false;
        }
    }

    @Override
    public Optional<PushRecordDo> getByIdempotentKey(String operationId, String eventType, String targetAccountId) {
        return Optional.ofNullable(pushRecordMapper.selectByIdempotentKey(operationId, eventType, targetAccountId))
                .map(this::toDomain);
    }

    @Override
    public Optional<PushRecordDo> getById(Long id) {
        return Optional.ofNullable(pushRecordMapper.selectPoById(id)).map(this::toDomain);
    }

    @Override
    public boolean markSent(Long id, int rowVersion, String externalCode, String externalMsgId,
                            Instant sentTime, Instant finishTime) {
        return pushRecordMapper.markSent(id, rowVersion, externalCode, externalMsgId,
                toDate(sentTime), toDate(finishTime)) > 0;
    }

    @Override
    public boolean markFailed(Long id, int rowVersion, String externalCode, String failReason, Instant finishTime) {
        return pushRecordMapper.markFailed(id, rowVersion, externalCode, failReason, toDate(finishTime)) > 0;
    }

    @Override
    public boolean scheduleRetry(Long id, int rowVersion, int retryCount, Instant nextRetryTime,
                                 String externalCode, String failReason) {
        return pushRecordMapper.scheduleRetry(id, rowVersion, retryCount, toDate(nextRetryTime),
                externalCode, failReason) > 0;
    }

    @Override
    public boolean claimRetry(Long id, int rowVersion, Instant now) {
        return pushRecordMapper.claimRetry(id, rowVersion, toDate(now)) > 0;
    }

    @Override
    public List<PushRecordDo> findDueRetries(Instant now, int limit) {
        return toDomainList(pushRecordMapper.selectDueRetries(toDate(now), limit));
    }

    @Override
    public List<Long> findExpiredIds(Instant now, int limit) {
        return pushRecordMapper.selectExpiredIds(toDate(now), limit);
    }

    @Override
    public long countExpired(Instant now) {
        return pushRecordMapper.countExpired(toDate(now));
    }

    @Override
    public int deleteByIds(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return 0;
        }
        return pushRecordMapper.deleteByIds(ids);
    }

    @Override
    public boolean existsByTemplateCode(String templateCode) {
        return pushRecordMapper.countByTemplateCode(templateCode) > 0;
    }

    @Override
    public List<PushRecordDo> page(PushRecordQuery query) {
        return toDomainPage(pushRecordMapper.selectPageByQuery(query));
    }

    private List<PushRecordDo> toDomainPage(List<PushRecordPo> poList) {
        List<PushRecordDo> result = new ArrayList<>(poList.size());
        for (PushRecordPo po : poList) {
            result.add(toDomain(po));
        }
        if (poList instanceof Page<?> page) {
            Page<PushRecordDo> domainPage = new Page<>(page.getPageNum(), page.getPageSize(), page.isCount());
            domainPage.setTotal(page.getTotal());
            domainPage.addAll(result);
            return domainPage;
        }
        return result;
    }

    private List<PushRecordDo> toDomainList(List<PushRecordPo> poList) {
        List<PushRecordDo> result = new ArrayList<>(poList.size());
        for (PushRecordPo po : poList) {
            result.add(toDomain(po));
        }
        return result;
    }

    private PushRecordPo toPo(PushRecordDo record) {
        return PushRecordPo.builder()
                .operationId(record.getOperationId())
                .eventType(record.getEventType())
                .targetAccountId(record.getTargetAccountId())
                .bizKey(record.getBizKey() == null ? "" : record.getBizKey())
                .templateCode(record.getTemplateCode())
                .vinMasked(record.getVinMasked())
                .vinHash(record.getVinHash())
                .pushState(record.getPushState() == null ? PushState.PENDING.name() : record.getPushState().name())
                .retryCount(record.getRetryCount())
                .nextRetryTime(toDate(record.getNextRetryTime()))
                .externalCode(record.getExternalCode())
                .externalMsgId(record.getExternalMsgId())
                .failReason(record.getFailReason())
                .extrasDigest(record.getExtrasDigest())
                .extrasKeys(record.getExtrasKeys())
                .occurredAt(toDate(record.getOccurredAt()))
                .retentionDays(record.getRetentionDays())
                .expireTime(toDate(record.getExpireTime()))
                .description(record.getDescription())
                .createTime(toDate(record.getCreateTime()))
                .createBy(record.getCreateBy())
                .modifyTime(toDate(record.getModifyTime()))
                .modifyBy(record.getModifyBy())
                .rowVersion(record.getRowVersion())
                .rowValid(record.isRowValid())
                .build();
    }

    private PushRecordDo toDomain(PushRecordPo po) {
        return PushRecordDo.builder()
                .id(po.getId())
                .operationId(po.getOperationId())
                .eventType(po.getEventType())
                .targetAccountId(po.getTargetAccountId())
                .bizKey(po.getBizKey())
                .templateCode(po.getTemplateCode())
                .vinMasked(po.getVinMasked())
                .vinHash(po.getVinHash())
                .pushState(PushState.of(po.getPushState()))
                .retryCount(po.getRetryCount() == null ? 0 : po.getRetryCount())
                .nextRetryTime(toInstant(po.getNextRetryTime()))
                .externalCode(po.getExternalCode())
                .externalMsgId(po.getExternalMsgId())
                .failReason(po.getFailReason())
                .extrasDigest(po.getExtrasDigest())
                .extrasKeys(po.getExtrasKeys())
                .occurredAt(toInstant(po.getOccurredAt()))
                .retentionDays(po.getRetentionDays() == null ? 0 : po.getRetentionDays())
                .expireTime(toInstant(po.getExpireTime()))
                .sentTime(toInstant(po.getSentTime()))
                .finishTime(toInstant(po.getFinishTime()))
                .description(po.getDescription())
                .createTime(toInstant(po.getCreateTime()))
                .createBy(po.getCreateBy())
                .modifyTime(toInstant(po.getModifyTime()))
                .modifyBy(po.getModifyBy())
                .rowVersion(po.getRowVersion() == null ? 0 : po.getRowVersion())
                .rowValid(Boolean.TRUE.equals(po.getRowValid()))
                .build();
    }

    private static Date toDate(Instant instant) {
        return instant == null ? null : Date.from(instant);
    }

    private static Instant toInstant(Date date) {
        return date == null ? null : date.toInstant();
    }

}
