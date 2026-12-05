package net.hwyz.iov.cloud.edd.umr.service.adapter.web.controller.mobile;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.hwyz.iov.cloud.edd.umr.service.adapter.web.assembler.MobileMessageAssembler;
import net.hwyz.iov.cloud.edd.umr.service.adapter.web.util.MobileAccountResolver;
import net.hwyz.iov.cloud.edd.umr.service.adapter.web.vo.MessageCategoryItemVo;
import net.hwyz.iov.cloud.edd.umr.service.adapter.web.vo.MessageItemVo;
import net.hwyz.iov.cloud.edd.umr.service.adapter.web.vo.MessagePageVo;
import net.hwyz.iov.cloud.edd.umr.service.adapter.web.vo.MessageUnreadCountVo;
import net.hwyz.iov.cloud.edd.umr.service.application.service.MessageMobileAppService;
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
 * accountId 仅取自 SGW 透传头；请求参数中的 accountId 一律忽略。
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
     * @param request HTTP 请求（携带 X-Account-Id）
     * @return 分类列表
     */
    @GetMapping("/categories")
    public List<MessageCategoryItemVo> categories(HttpServletRequest request) {
        String accountId = mobileAccountResolver.require(request);
        return MobileMessageAssembler.fromCategoryResults(messageMobileAppService.categories(accountId));
    }

    /**
     * 游标分页查询消息（按 publishTime 倒序）。
     *
     * @param cursor       游标
     * @param pageSize     页大小（默认 20，上限 50）
     * @param categoryCode 分类代码
     * @param request      HTTP 请求
     * @return 分页结果
     */
    @GetMapping("/page")
    public MessagePageVo page(@RequestParam(required = false) String cursor,
                              @RequestParam(required = false) Integer pageSize,
                              @RequestParam(required = false) String categoryCode,
                              HttpServletRequest request) {
        String accountId = mobileAccountResolver.require(request);
        return MobileMessageAssembler.fromPageResult(
                messageMobileAppService.page(accountId, cursor, pageSize, categoryCode));
    }

    /**
     * 未读数（总数与各分类）。
     *
     * @param request HTTP 请求
     * @return 未读数
     */
    @GetMapping("/unread-count")
    public MessageUnreadCountVo unreadCount(HttpServletRequest request) {
        String accountId = mobileAccountResolver.require(request);
        return MobileMessageAssembler.fromUnreadResult(messageMobileAppService.unreadCount(accountId));
    }

    /**
     * 消息详情（默认不自动标记已读）。
     *
     * @param id      消息 id
     * @param request HTTP 请求
     * @return 详情
     */
    @GetMapping("/{id}")
    public MessageItemVo detail(@PathVariable Long id, HttpServletRequest request) {
        String accountId = mobileAccountResolver.require(request);
        return MobileMessageAssembler.fromItemResult(messageMobileAppService.detail(accountId, id));
    }

    /**
     * 单条已读（幂等）。
     *
     * @param id      消息 id
     * @param request HTTP 请求
     */
    @PostMapping("/{id}/read")
    public void read(@PathVariable Long id, HttpServletRequest request) {
        String accountId = mobileAccountResolver.require(request);
        messageMobileAppService.read(accountId, id);
    }

    /**
     * 全部已读（可带分类）。
     *
     * @param categoryCode 分类代码
     * @param request      HTTP 请求
     * @return 影响行数
     */
    @PostMapping("/read-all")
    public Integer readAll(@RequestParam(required = false) String categoryCode, HttpServletRequest request) {
        String accountId = mobileAccountResolver.require(request);
        return messageMobileAppService.readAll(accountId, categoryCode);
    }

    /**
     * 逻辑删除本账号收件箱记录。
     *
     * @param id      消息 id
     * @param request HTTP 请求
     */
    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id, HttpServletRequest request) {
        String accountId = mobileAccountResolver.require(request);
        messageMobileAppService.delete(accountId, id);
    }

}
