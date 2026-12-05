package net.hwyz.iov.cloud.edd.umr.service.adapter.web.vo;

import lombok.Data;

import java.util.List;

/**
 * APP 消息游标分页 VO。
 *
 * @author hwyz_leo
 */
@Data
public class MessagePageVo {

    private List<MessageItemVo> items;
    private String nextCursor;

}
