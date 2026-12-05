package net.hwyz.iov.cloud.edd.umr.api.vo.result;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 消息中心站内信发送响应（内部契约）。
 * <p>
 * 2xx 仅表示消息已受理，不表示推送已送达。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MessageSendResponse {

    /**
     * 本次新增收件箱记录数
     */
    private int acceptedCount;
    /**
     * 幂等跳过的账号数
     */
    private int skippedCount;

}
