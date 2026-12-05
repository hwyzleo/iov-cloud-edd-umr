package net.hwyz.iov.cloud.edd.umr.service.application.dto.result;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * MPT 消息结果（白名单字段）。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MessageResult {

    private Long id;
    private String categoryCode;
    private String title;
    private String content;
    private String templateCode;
    private String source;
    private String targetType;
    private List<String> targetAccountIds;
    private String deepLink;
    private Map<String, Object> bizParams;
    private String bizKey;
    private String state;
    private Instant publishTime;
    private Instant revokeTime;
    private Instant expireTime;
    private boolean pushEnabled;
    private String pushTemplateCode;
    private Integer rowVersion;
    private Boolean rowValid;
    private Instant createTime;
    private String createBy;
    private Instant modifyTime;
    private String modifyBy;

}
