package net.hwyz.iov.cloud.edd.umr.service.adapter.web.vo;

import lombok.Data;

import java.time.Instant;

/**
 * MPT 发送记录 VO（白名单字段）。
 *
 * @author hwyz_leo
 */
@Data
public class MptMessageRecordVo {

    private Long id;
    private Long messageId;
    private String accountId;
    private String categoryCode;
    private String categoryName;
    private String title;
    private String messageState;
    private Instant publishTime;
    private Instant expireTime;
    private Instant readTime;
    private Long pushRecordId;
    private Instant createTime;
    private Boolean rowValid;

}
