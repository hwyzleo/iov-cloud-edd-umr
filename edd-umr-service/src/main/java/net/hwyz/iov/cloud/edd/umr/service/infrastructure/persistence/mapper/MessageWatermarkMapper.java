package net.hwyz.iov.cloud.edd.umr.service.infrastructure.persistence.mapper;

import net.hwyz.iov.cloud.edd.umr.service.infrastructure.persistence.po.MessageWatermarkPo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Date;

/**
 * 全员公告物化水位表 DAO。
 *
 * @author hwyz_leo
 */
@Mapper
public interface MessageWatermarkMapper {

    /**
     * 按账号查询水位。
     */
    MessageWatermarkPo selectByAccount(@Param("accountId") String accountId);

    /**
     * 幂等插入账号水位（默认 1970-01-01）。
     */
    int insertIgnoreAccount(@Param("accountId") String accountId, @Param("now") Date now);

    /**
     * 前进水位（GREATEST，不回退）。
     */
    int advanceWatermark(@Param("accountId") String accountId,
                         @Param("watermark") Date watermark,
                         @Param("now") Date now);

}
