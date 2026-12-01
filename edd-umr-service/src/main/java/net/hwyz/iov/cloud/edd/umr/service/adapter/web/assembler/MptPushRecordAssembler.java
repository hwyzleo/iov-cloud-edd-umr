package net.hwyz.iov.cloud.edd.umr.service.adapter.web.assembler;

import net.hwyz.iov.cloud.edd.umr.service.adapter.web.vo.MptPushRecordVo;
import net.hwyz.iov.cloud.edd.umr.service.application.dto.result.PushRecordResult;

/**
 * MPT 投递记录结果装配器。
 *
 * @author hwyz_leo
 */
public final class MptPushRecordAssembler {

    private MptPushRecordAssembler() {
    }

    /**
     * 结果转 VO。
     *
     * @param result 查询结果
     * @return VO
     */
    public static MptPushRecordVo fromResult(PushRecordResult result) {
        if (result == null) {
            return null;
        }
        MptPushRecordVo vo = new MptPushRecordVo();
        vo.setId(result.getId());
        vo.setOperationId(result.getOperationId());
        vo.setEventType(result.getEventType());
        vo.setAccountId(result.getAccountId());
        vo.setBizKey(result.getBizKey());
        vo.setTemplateCode(result.getTemplateCode());
        vo.setState(result.getState());
        vo.setRetryCount(result.getRetryCount());
        vo.setNextRetryTime(result.getNextRetryTime());
        vo.setExternalCode(result.getExternalCode());
        vo.setExternalMsgId(result.getExternalMsgId());
        vo.setFailReason(result.getFailReason());
        vo.setOccurredAt(result.getOccurredAt());
        vo.setCreateTime(result.getCreateTime());
        vo.setSentTime(result.getSentTime());
        vo.setFinishTime(result.getFinishTime());
        vo.setExpireTime(result.getExpireTime());
        vo.setVinMasked(result.getVinMasked());
        return vo;
    }

}
