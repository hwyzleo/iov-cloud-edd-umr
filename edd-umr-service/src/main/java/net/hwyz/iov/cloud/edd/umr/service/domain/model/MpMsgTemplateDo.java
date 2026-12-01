package net.hwyz.iov.cloud.edd.umr.service.domain.model;

import cn.hutool.core.util.StrUtil;
import lombok.Getter;
import lombok.experimental.SuperBuilder;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.MessageVo;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.NotificationVo;
import net.hwyz.iov.cloud.framework.common.domain.BaseDo;
import net.hwyz.iov.cloud.framework.common.domain.DomainObj;
import net.hwyz.iov.cloud.framework.common.enums.Os;

import java.time.Instant;
import java.util.Set;

/**
 * 手机消息模板领域对象。
 * <p>
 * 同时保留渲染视图（notification/message）与 MPT 管理所需的原始字段（msgTitle/msgContent/msgConfig）。
 * 模板通道无关：type=MP 仅表示既有模板类型，不代表绑定 JPUSH 通道。
 *
 * @author hwyz_leo
 */
@Getter
@SuperBuilder
public class MpMsgTemplateDo extends BaseDo<Long> implements DomainObj<MpMsgTemplateDo> {

    /**
     * 模板名称
     */
    private String name;
    /**
     * 模板代码
     */
    private String code;
    /**
     * 模板类型（本期仅 MP）
     */
    private String type;
    /**
     * 消息标题（notification.alert / message.title 的持久化来源）
     */
    private String msgTitle;
    /**
     * 消息内容
     */
    private String msgContent;
    /**
     * 消息设置 JSON 原文
     */
    private String msgConfig;
    /**
     * 备注
     */
    private String description;
    /**
     * 记录版本
     */
    private Integer rowVersion;
    /**
     * 记录是否有效
     */
    private Boolean rowValid;
    /**
     * 创建时间
     */
    private Instant createTime;
    /**
     * 创建者
     */
    private String createBy;
    /**
     * 修改时间
     */
    private Instant modifyTime;
    /**
     * 修改者
     */
    private String modifyBy;
    /**
     * 推送平台
     * 为空默认全平台
     */
    private Set<Os> platform;
    /**
     * 通知
     */
    private NotificationVo notification;
    /**
     * 自定义消息
     */
    private MessageVo message;

    public void init() {
        stateInit();
    }

    /**
     * 更新模板名称
     *
     * @param name 模板名称
     */
    public void updateName(String name) {
        if (StrUtil.isNotBlank(name) && !name.equals(this.name)) {
            this.name = name;
            stateChange();
        }
    }

    /**
     * 更新模板管理字段。
     *
     * @param name        模板名称
     * @param code        模板代码
     * @param type        模板类型
     * @param msgTitle    消息标题
     * @param msgContent  消息内容
     * @param msgConfig   消息设置 JSON
     * @param description 备注
     */
    public void update(String name, String code, String type, String msgTitle, String msgContent,
                       String msgConfig, String description) {
        this.name = name;
        this.code = code;
        this.type = type;
        this.msgTitle = msgTitle;
        this.msgContent = msgContent;
        this.msgConfig = msgConfig;
        this.description = description;
        stateChange();
    }

    /**
     * 标记为已加载（持久化态）。
     */
    public void load() {
        stateLoad();
    }

}
