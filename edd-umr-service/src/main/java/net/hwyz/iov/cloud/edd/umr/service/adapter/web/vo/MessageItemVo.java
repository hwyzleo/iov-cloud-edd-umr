package net.hwyz.iov.cloud.edd.umr.service.adapter.web.vo;

import lombok.Data;

import java.time.Instant;
import java.util.Map;

/**
 * APP 消息列表项 VO。
 *
 * @author hwyz_leo
 */
@Data
public class MessageItemVo {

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
