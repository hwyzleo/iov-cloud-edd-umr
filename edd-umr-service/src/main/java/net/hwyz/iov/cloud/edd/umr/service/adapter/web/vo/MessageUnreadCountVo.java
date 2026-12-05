package net.hwyz.iov.cloud.edd.umr.service.adapter.web.vo;

import lombok.Data;

import java.util.List;

/**
 * APP 未读数 VO。
 *
 * @author hwyz_leo
 */
@Data
public class MessageUnreadCountVo {

    private long total;
    private List<MessageUnreadCategoryVo> categories;

}
