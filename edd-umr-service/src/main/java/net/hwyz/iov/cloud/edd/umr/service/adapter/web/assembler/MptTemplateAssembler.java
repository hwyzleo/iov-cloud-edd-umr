package net.hwyz.iov.cloud.edd.umr.service.adapter.web.assembler;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import net.hwyz.iov.cloud.edd.umr.service.adapter.web.vo.MptTemplateVo;
import net.hwyz.iov.cloud.edd.umr.service.application.dto.cmd.TemplateCreateCmd;
import net.hwyz.iov.cloud.edd.umr.service.application.dto.cmd.TemplateUpdateCmd;
import net.hwyz.iov.cloud.edd.umr.service.application.dto.result.TemplateResult;

/**
 * MPT 模板 VO/命令装配器。
 *
 * @author hwyz_leo
 */
public final class MptTemplateAssembler {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private MptTemplateAssembler() {
    }

    /**
     * 结果转 VO（msgConfig 输出为 JSON Object）。
     *
     * @param result 查询结果
     * @return VO
     */
    public static MptTemplateVo fromResult(TemplateResult result) {
        if (result == null) {
            return null;
        }
        MptTemplateVo vo = new MptTemplateVo();
        vo.setId(result.getId());
        vo.setName(result.getName());
        vo.setCode(result.getCode());
        vo.setType(result.getType());
        vo.setMsgTitle(result.getMsgTitle());
        vo.setMsgContent(result.getMsgContent());
        vo.setMsgConfig(parse(result.getMsgConfig()));
        vo.setDescription(result.getDescription());
        vo.setRowVersion(result.getRowVersion());
        vo.setRowValid(result.getRowValid());
        return vo;
    }

    /**
     * VO 转新增命令。
     *
     * @param vo       VO
     * @param operator 操作员
     * @return 命令
     */
    public static TemplateCreateCmd toCreateCmd(MptTemplateVo vo, String operator) {
        return TemplateCreateCmd.builder()
                .name(vo.getName())
                .code(vo.getCode())
                .type(vo.getType())
                .msgTitle(vo.getMsgTitle())
                .msgContent(vo.getMsgContent())
                .msgConfig(vo.getMsgConfig())
                .description(vo.getDescription())
                .operator(operator)
                .build();
    }

    /**
     * VO 转修改命令。
     *
     * @param vo       VO
     * @param operator 操作员
     * @return 命令
     */
    public static TemplateUpdateCmd toUpdateCmd(MptTemplateVo vo, String operator) {
        return TemplateUpdateCmd.builder()
                .id(vo.getId())
                .rowVersion(vo.getRowVersion())
                .name(vo.getName())
                .code(vo.getCode())
                .type(vo.getType())
                .msgTitle(vo.getMsgTitle())
                .msgContent(vo.getMsgContent())
                .msgConfig(vo.getMsgConfig())
                .description(vo.getDescription())
                .operator(operator)
                .build();
    }

    private static JsonNode parse(String json) {
        if (json == null || json.isBlank()) {
            return null;
        }
        try {
            return OBJECT_MAPPER.readTree(json);
        } catch (Exception e) {
            return null;
        }
    }

}
