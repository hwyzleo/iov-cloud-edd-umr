package net.hwyz.iov.cloud.edd.umr.service.application.dto.result;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.Map;

/**
 * APP 消息列表/详情结果。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MessageInboxItemResult {

    private Long id;
    private Long messageId;
    private String categoryCode;
    private String categoryName;
    private String title;
    private String content;
    private Instant publishTime;
    private boolean read;
    private String deepLink;
    private Map<String, Object> bizParams;

}
