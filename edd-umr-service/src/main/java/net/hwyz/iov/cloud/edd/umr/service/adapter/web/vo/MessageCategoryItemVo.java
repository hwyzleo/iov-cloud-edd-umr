package net.hwyz.iov.cloud.edd.umr.service.adapter.web.vo;

import lombok.Data;

/**
 * APP 消息分类 VO（含未读数）。
 *
 * @author hwyz_leo
 */
@Data
public class MessageCategoryItemVo {

    private String code;
    private String name;
    private Integer sort;
    private Long unreadCount;

}
