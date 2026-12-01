package net.hwyz.iov.cloud.edd.umr.service.domain.model.service;

import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.PushTarget;

import java.util.List;

/**
 * 推送目标选择策略（保留后续切换能力）。
 *
 * @author hwyz_leo
 */
public interface PushTargetSelectionPolicy {

    /**
     * 从账号设备列表中选出本次投递目标。
     *
     * @param targets 账号全部设备
     * @return 选中目标
     */
    List<PushTarget> select(List<PushTarget> targets);

}
