package net.hwyz.iov.cloud.edd.umr.service.infrastructure.persistence.po;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * 待物化全员公告候选数据对象。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AnnouncementCandidatePo {

    private Long messageId;
    private Date publishTime;

}
