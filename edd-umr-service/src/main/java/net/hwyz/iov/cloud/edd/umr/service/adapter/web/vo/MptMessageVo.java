package net.hwyz.iov.cloud.edd.umr.service.adapter.web.vo;

import lombok.Data;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * MPT 消息管理 VO（新增/修改入参与详情出参共用）。
 *
 * @author hwyz_leo
 */
@Data
public class MptMessageVo {

    private Long id;
    private String categoryCode;
    private String templateCode;
    private Map<String, Object> params;
    private String deepLink;
    private Map<String, Object> bizParams;
    private String targetType;
    private List<String> targetAccountIds;
    private Integer ttlDays;
    private boolean pushEnabled;
    private String pushTemplateCode;
    private String bizKey;
    private Integer rowVersion;

    /** 以下为只读字段 **/
    private String title;
    private String content;
    private String source;
    private String state;
    private Instant publishTime;
    private Instant revokeTime;
    private Instant expireTime;
    private Boolean rowValid;
    private Instant createTime;
    private Instant modifyTime;

}
