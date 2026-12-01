package net.hwyz.iov.cloud.edd.umr.service.application.dto.cmd;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 模板测试推送命令。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TemplateTestPushCmd {

    /** 模板主键 **/
    private Long templateId;
    /** 测试账号ID **/
    private String accountId;
    /** 操作员（限流键） **/
    private String operator;

}
