package net.hwyz.iov.cloud.edd.umr.service.adapter.web.vo;

import lombok.Data;
import lombok.EqualsAndHashCode;
import net.hwyz.iov.cloud.framework.common.bean.BaseRequest;

/**
 * MPT 消息分页查询 VO。
 *
 * @author hwyz_leo
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class MptMessageQueryVo extends BaseRequest {

    private String categoryCode;
    private String templateCode;
    private String state;
    private String source;
    private String targetType;
    private String title;
    private String bizKey;
    private String beginTime;
    private String endTime;
    /** 是否有效，默认 1 **/
    private Integer rowValid;

    public Integer effectiveRowValid() {
        return rowValid == null ? 1 : rowValid;
    }

    /**
     * 兼容 params[beginTime] 查询参数。
     *
     * @return beginTime 原始值
     */
    public String resolveBeginTime() {
        return beginTime != null ? beginTime : param("beginTime");
    }

    /**
     * 兼容 params[endTime] 查询参数。
     *
     * @return endTime 原始值
     */
    public String resolveEndTime() {
        return endTime != null ? endTime : param("endTime");
    }

    private String param(String name) {
        Object value = getParams().get(name);
        return value == null ? null : String.valueOf(value);
    }

}
