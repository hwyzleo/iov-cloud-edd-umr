package net.hwyz.iov.cloud.edd.umr.service.adapter.web.controller.mobile;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.edd.umr.service.adapter.web.assembler.MobileMessageAssembler;
import net.hwyz.iov.cloud.edd.umr.service.adapter.web.util.MobileAccountResolver;
import net.hwyz.iov.cloud.edd.umr.service.adapter.web.vo.MessageCategoryItemVo;
import net.hwyz.iov.cloud.edd.umr.service.adapter.web.vo.MessageItemVo;
import net.hwyz.iov.cloud.edd.umr.service.adapter.web.vo.MessagePageVo;
import net.hwyz.iov.cloud.edd.umr.service.adapter.web.vo.MessageUnreadCountVo;
import net.hwyz.iov.cloud.edd.umr.service.application.service.MessageMobileAppService;
import net.hwyz.iov.cloud.framework.common.bean.ApiResponse;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * APP 消息中心接口（SGW → UMR）。
 * <p>
 * 鉴权边界在 SGW + CIAM：本服务不校验登录态、不自造身份头，仅消费框架安全上下文中的
 * {@code X-User-Id}（由 {@code framework-security-starter} 的 {@code HeaderInterceptor} 写入）；
 * 请求参数中的 accountId 一律忽略。可信标识缺失属网关透传故障 → HTTP 500，不返回 401。
 * <p>
 * 端上（用户面）接口统一返回 {@link ApiResponse} 包络，无返回值的端点返回 {@code ApiResponse.ok()}。
 *
 * @author hwyz_leo
 */
@Slf4j
@RestController
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "umr.message", name = "enabled", havingValue = "true", matchIfMissing = true)
@RequestMapping("/api/mobile/message/v1")
public class MessageMobileController {

    private final MessageMobileAppService messageMobileAppService;
    private final MobileAccountResolver mobileAccountResolver;

    /**
     * 有效分类列表（含未读数）。
     *
     * @return 分类列表
     */
    @GetMapping("/categories")
    public ApiResponse<List<MessageCategoryItemVo>> categories() {
        String accountId = mobileAccountResolver.require();
        return ApiResponse.ok(MobileMessageAssembler.fromCategoryResults(messageMobileAppService.categories(accountId)));
    }

    /**
     * 游标分页查询消息（按 publishTime 倒序）。
     *
     * @param cursor       游标
     * @param pageSize     页大小（默认 20，上限 50）
     * @param categoryCode 分类代码
     * @return 分页结果
     */
    @GetMapping("/page")
    public ApiResponse<MessagePageVo> page(@RequestParam(required = false) String cursor,
                                          @RequestParam(required = false) Integer pageSize,
                                          @RequestParam(required = false) String categoryCode) {
        String accountId = mobileAccountResolver.require();
        return ApiResponse.ok(MobileMessageAssembler.fromPageResult(
                messageMobileAppService.page(accountId, cursor, pageSize, categoryCode)));
    }

    /**
     * 未读数（总数与各分类）。
     *
     * @return 未读数
     */
    @GetMapping("/unread-count")
    public ApiResponse<MessageUnreadCountVo> unreadCount() {
        String accountId = mobileAccountResolver.require();
        return ApiResponse.ok(MobileMessageAssembler.fromUnreadResult(messageMobileAppService.unreadCount(accountId)));
    }

    /**
     * 消息详情（默认不自动标记已读）。
     *
     * @param id 消息 id
     * @return 详情
     */
    @GetMapping("/{id}")
    public ApiResponse<MessageItemVo> detail(@PathVariable Long id) {
        String accountId = mobileAccountResolver.require();
        return ApiResponse.ok(MobileMessageAssembler.fromItemResult(messageMobileAppService.detail(accountId, id)));
    }

    /**
     * 单条已读（幂等）。
     *
     * @param id 消息 id
     * @return 空数据包络
     */
    @PostMapping("/{id}/read")
    public ApiResponse<Void> read(@PathVariable Long id) {
        String accountId = mobileAccountResolver.require();
        messageMobileAppService.read(accountId, id);
        return ApiResponse.ok();
    }

    /**
     * 全部已读（可带分类）。
     *
     * @param categoryCode 分类代码
     * @return 影响行数
     */
    @PostMapping("/read-all")
    public ApiResponse<Integer> readAll(@RequestParam(required = false) String categoryCode) {
        String accountId = mobileAccountResolver.require();
        return ApiResponse.ok(messageMobileAppService.readAll(accountId, categoryCode));
    }

    /**
     * 逻辑删除本账号收件箱记录。
     *
     * @param id 消息 id
     * @return 空数据包络
     */
    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        String accountId = mobileAccountResolver.require();
        messageMobileAppService.delete(accountId, id);
        return ApiResponse.ok();
    }

}
