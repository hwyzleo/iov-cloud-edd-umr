package net.hwyz.iov.cloud.edd.umr.service.adapter.web.assembler;

import net.hwyz.iov.cloud.edd.umr.service.adapter.web.vo.MptMessageCategoryVo;
import net.hwyz.iov.cloud.edd.umr.service.adapter.web.vo.MptMessageRecordVo;
import net.hwyz.iov.cloud.edd.umr.service.adapter.web.vo.MptMessageVo;
import net.hwyz.iov.cloud.edd.umr.service.application.dto.cmd.MessageCategoryCmd;
import net.hwyz.iov.cloud.edd.umr.service.application.dto.cmd.MessageMgmtCmd;
import net.hwyz.iov.cloud.edd.umr.service.application.dto.result.MessageCategoryResult;
import net.hwyz.iov.cloud.edd.umr.service.application.dto.result.MessageRecordResult;
import net.hwyz.iov.cloud.edd.umr.service.application.dto.result.MessageResult;

/**
 * MPT 消息中心结果装配器。
 *
 * @author hwyz_leo
 */
public final class MptMessageAssembler {

    private MptMessageAssembler() {
    }

    /**
     * 消息结果转 VO。
     *
     * @param result 查询结果
     * @return VO
     */
    public static MptMessageVo fromResult(MessageResult result) {
        if (result == null) {
            return null;
        }
        MptMessageVo vo = new MptMessageVo();
        vo.setId(result.getId());
        vo.setCategoryCode(result.getCategoryCode());
        vo.setTemplateCode(result.getTemplateCode());
        vo.setDeepLink(result.getDeepLink());
        vo.setBizParams(result.getBizParams());
        vo.setTargetType(result.getTargetType());
        vo.setTargetAccountIds(result.getTargetAccountIds());
        vo.setPushEnabled(result.isPushEnabled());
        vo.setPushTemplateCode(result.getPushTemplateCode());
        vo.setBizKey(result.getBizKey());
        vo.setRowVersion(result.getRowVersion());
        vo.setTitle(result.getTitle());
        vo.setContent(result.getContent());
        vo.setSource(result.getSource());
        vo.setState(result.getState());
        vo.setPublishTime(result.getPublishTime());
        vo.setRevokeTime(result.getRevokeTime());
        vo.setExpireTime(result.getExpireTime());
        vo.setRowValid(result.getRowValid());
        vo.setCreateTime(result.getCreateTime());
        vo.setModifyTime(result.getModifyTime());
        return vo;
    }

    /**
     * 新增命令。
     *
     * @param vo       VO
     * @param operator 操作员
     * @return 命令
     */
    public static MessageMgmtCmd toCreateCmd(MptMessageVo vo, String operator) {
        return toCmd(vo, null, operator);
    }

    /**
     * 修改命令。
     *
     * @param vo       VO
     * @param operator 操作员
     * @return 命令
     */
    public static MessageMgmtCmd toUpdateCmd(MptMessageVo vo, String operator) {
        return toCmd(vo, vo.getId(), operator);
    }

    private static MessageMgmtCmd toCmd(MptMessageVo vo, Long id, String operator) {
        return MessageMgmtCmd.builder()
                .id(id)
                .categoryCode(vo.getCategoryCode())
                .templateCode(vo.getTemplateCode())
                .params(vo.getParams())
                .deepLink(vo.getDeepLink())
                .bizParams(vo.getBizParams())
                .targetType(vo.getTargetType())
                .targetAccountIds(vo.getTargetAccountIds())
                .ttlDays(vo.getTtlDays())
                .pushEnabled(vo.isPushEnabled())
                .pushTemplateCode(vo.getPushTemplateCode())
                .bizKey(vo.getBizKey())
                .rowVersion(vo.getRowVersion())
                .operator(operator)
                .build();
    }

    /**
     * 分类结果转 VO。
     *
     * @param result 查询结果
     * @return VO
     */
    public static MptMessageCategoryVo fromCategoryResult(MessageCategoryResult result) {
        if (result == null) {
            return null;
        }
        MptMessageCategoryVo vo = new MptMessageCategoryVo();
        vo.setId(result.getId());
        vo.setCode(result.getCode());
        vo.setName(result.getName());
        vo.setSort(result.getSort());
        vo.setDescription(result.getDescription());
        vo.setRowVersion(result.getRowVersion());
        vo.setRowValid(result.getRowValid());
        return vo;
    }

    /**
     * 分类新增命令。
     *
     * @param vo       VO
     * @param operator 操作员
     * @return 命令
     */
    public static MessageCategoryCmd toCategoryCreateCmd(MptMessageCategoryVo vo, String operator) {
        return toCategoryCmd(vo, null, operator);
    }

    /**
     * 分类修改命令。
     *
     * @param vo       VO
     * @param operator 操作员
     * @return 命令
     */
    public static MessageCategoryCmd toCategoryUpdateCmd(MptMessageCategoryVo vo, String operator) {
        return toCategoryCmd(vo, vo.getId(), operator);
    }

    private static MessageCategoryCmd toCategoryCmd(MptMessageCategoryVo vo, Long id, String operator) {
        return MessageCategoryCmd.builder()
                .id(id)
                .code(vo.getCode())
                .name(vo.getName())
                .sort(vo.getSort())
                .description(vo.getDescription())
                .rowVersion(vo.getRowVersion())
                .operator(operator)
                .build();
    }

    /**
     * 发送记录结果转 VO。
     *
     * @param result 查询结果
     * @return VO
     */
    public static MptMessageRecordVo fromRecordResult(MessageRecordResult result) {
        if (result == null) {
            return null;
        }
        MptMessageRecordVo vo = new MptMessageRecordVo();
        vo.setId(result.getId());
        vo.setMessageId(result.getMessageId());
        vo.setAccountId(result.getAccountId());
        vo.setCategoryCode(result.getCategoryCode());
        vo.setCategoryName(result.getCategoryName());
        vo.setTitle(result.getTitle());
        vo.setMessageState(result.getMessageState());
        vo.setPublishTime(result.getPublishTime());
        vo.setExpireTime(result.getExpireTime());
        vo.setReadTime(result.getReadTime());
        vo.setPushRecordId(result.getPushRecordId());
        vo.setCreateTime(result.getCreateTime());
        vo.setRowValid(result.getRowValid());
        return vo;
    }

}
