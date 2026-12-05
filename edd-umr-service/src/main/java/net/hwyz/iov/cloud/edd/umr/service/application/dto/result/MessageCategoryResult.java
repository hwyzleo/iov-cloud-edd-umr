package net.hwyz.iov.cloud.edd.umr.service.application.dto.result;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * MPT 消息分类结果。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MessageCategoryResult {

    private Long id;
    private String code;
    private String name;
    private Integer sort;
    private String description;
    private Integer rowVersion;
    private Boolean rowValid;
    private Instant createTime;
    private Instant modifyTime;
    private Long unreadCount;

}
