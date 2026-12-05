package net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * 待物化的全员公告候选（messageId + 发布时间）。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AnnouncementCandidate {

    /** 消息主体 id **/
    private Long messageId;
    /** 发布时间 **/
    private Instant publishTime;

}
