package net.hwyz.iov.cloud.edd.umr.service.adapter.web.vo;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 模板测试推送请求体（仅 accountId）。
 *
 * @author hwyz_leo
 */
@Data
public class MptTestPushVo {

    @NotBlank(message = "测试账号不能为空")
    private String accountId;

}
