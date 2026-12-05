package net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 分类未读数。
 *
 * @author hwyz_leo
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MessageUnreadCount {

    /** 分类代码 **/
    private String code;
    /** 未读数 **/
    private long count;

}
