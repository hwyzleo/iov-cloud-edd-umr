package net.hwyz.iov.cloud.edd.umr.service.application.dto.result;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 内部契约：站内信发送结果。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MessageSendResult {

    /** 本次新增收件箱记录数 **/
    private int acceptedCount;
    /** 幂等跳过账号数 **/
    private int skippedCount;

}
