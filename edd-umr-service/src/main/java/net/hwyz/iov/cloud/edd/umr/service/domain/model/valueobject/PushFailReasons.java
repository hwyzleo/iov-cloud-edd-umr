package net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject;

/**
 * 投递失败原因稳定枚举码（不写入异常明文）。
 *
 * @author hwyz_leo
 */
public final class PushFailReasons {

    /** 无有效 JPUSH 目标 **/
    public static final String NO_PUSH_TARGET = "NO_PUSH_TARGET";
    /** CIAM 显式技术异常 **/
    public static final String ACCOUNT_UNAVAILABLE = "ACCOUNT_UNAVAILABLE";
    /** 模板不存在或非法 **/
    public static final String TEMPLATE_NOT_FOUND = "TEMPLATE_NOT_FOUND";
    /** 通道业务拒绝 **/
    public static final String CHANNEL_REJECTED = "CHANNEL_REJECTED";
    /** 重试预算耗尽 **/
    public static final String RETRY_EXHAUSTED = "RETRY_EXHAUSTED";
    /** 通道技术错误 **/
    public static final String CHANNEL_ERROR = "CHANNEL_ERROR";
    /** 非 JPUSH 通道跳过（仅日志/观测，不落记录） **/
    public static final String UNSUPPORTED_CHANNEL = "UNSUPPORTED_CHANNEL";

    private PushFailReasons() {
    }

}
