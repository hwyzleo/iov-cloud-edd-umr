package net.hwyz.iov.cloud.edd.umr.service.adapter.web.controller.mobile;

import net.hwyz.iov.cloud.edd.umr.service.BaseTest;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.MessageDo;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.MessageRecipientDo;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.MessageSource;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.MessageState;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.MessageTargetType;
import net.hwyz.iov.cloud.edd.umr.service.domain.repository.MessageRecipientRepository;
import net.hwyz.iov.cloud.edd.umr.service.domain.repository.MessageRepository;
import net.hwyz.iov.cloud.framework.common.constant.CustomHeaders;
import net.hwyz.iov.cloud.framework.security.interceptor.HeaderInterceptor;
import net.hwyz.iov.cloud.framework.web.handler.GlobalExceptionHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * APP 消息中心接口集成测试（平台身份头透传、游标分页、已读与删除）。
 * <p>
 * 鉴权边界在 SGW + CIAM：测试通过框架 {@link HeaderInterceptor} 模拟 SGW 注入的 {@code X-User-Id}，
 * 验证 UMR 只消费安全上下文；缺可信身份头为内部错误（500），不得为 401。
 *
 * @author hwyz_leo
 */
class MessageMobileControllerIT extends BaseTest {

    /** 框架成功码 **/
    private static final String SUCCESS_CODE = "000000";
    /** 框架参数错误码 **/
    private static final String INVALID_PARAM_CODE = "100001";
    /** 框架系统内部错误码 **/
    private static final String INTERNAL_ERROR_CODE = "100002";
    /** 框架资源不存在码 **/
    private static final String NOT_FOUND_CODE = "100004";

    @Autowired
    private MessageMobileController messageMobileController;
    @Autowired
    private MessageRepository messageRepository;
    @Autowired
    private MessageRecipientRepository messageRecipientRepository;

    private MockMvc mockMvc;

    @BeforeEach
    void setUpMockMvc() {
        mockMvc = MockMvcBuilders.standaloneSetup(messageMobileController)
                .addInterceptors(new HeaderInterceptor())
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    @DisplayName("缺可信身份头返回 500，严禁 401（真实 401 只来自 SGW）")
    void missingIdentityIsServerError() throws Exception {
        mockMvc.perform(get("/api/mobile/message/v1/page"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value(INTERNAL_ERROR_CODE));
        mockMvc.perform(get("/api/mobile/message/v1/unread-count"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value(INTERNAL_ERROR_CODE));
        mockMvc.perform(post("/api/mobile/message/v1/read-all"))
                .andExpect(status().isInternalServerError());
    }

    @Test
    @DisplayName("TC-004-04：按平台身份头返回本账号消息，忽略 accountId 查询参数")
    void pageUsesIdentityHeaderOnly() throws Exception {
        Instant now = Instant.now().truncatedTo(ChronoUnit.MILLIS);
        String accountId = "acc-" + UUID.randomUUID();
        String otherAccount = "acc-" + UUID.randomUUID();
        Long messageId = publishedMessage(accountId, otherAccount, now);

        mockMvc.perform(get("/api/mobile/message/v1/page")
                        .header(CustomHeaders.USER_ID, accountId)
                        .param("accountId", otherAccount)
                        .param("pageSize", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(SUCCESS_CODE))
                .andExpect(jsonPath("$.data.items.length()").value(1))
                .andExpect(jsonPath("$.data.items[0].messageId").value(messageId))
                .andExpect(jsonPath("$.data.items[0].read").value(false));

        mockMvc.perform(get("/api/mobile/message/v1/page").header(CustomHeaders.USER_ID, otherAccount))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items.length()").value(1));

        mockMvc.perform(get("/api/mobile/message/v1/page").header(CustomHeaders.USER_ID, "acc-" + UUID.randomUUID()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items.length()").value(0));
    }

    @Test
    @DisplayName("非法游标按信封面返回 HTTP 200 + 参数错误码")
    void invalidCursor() throws Exception {
        mockMvc.perform(get("/api/mobile/message/v1/page")
                        .header(CustomHeaders.USER_ID, "acc-" + UUID.randomUUID())
                        .param("cursor", "not-base64!"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(INVALID_PARAM_CODE));
    }

    @Test
    @DisplayName("详情、已读、全部已读与删除均按安全上下文账号处理")
    void detailReadAndDelete() throws Exception {
        Instant now = Instant.now().truncatedTo(ChronoUnit.MILLIS);
        String accountId = "acc-" + UUID.randomUUID();
        String otherAccount = "acc-" + UUID.randomUUID();
        Long messageId = publishedMessage(accountId, otherAccount, now);

        mockMvc.perform(get("/api/mobile/message/v1/" + messageId).header(CustomHeaders.USER_ID, accountId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(SUCCESS_CODE))
                .andExpect(jsonPath("$.data.content").value("正文"))
                .andExpect(jsonPath("$.data.deepLink").value("iovapp://message/detail"));

        mockMvc.perform(post("/api/mobile/message/v1/" + messageId + "/read")
                        .header(CustomHeaders.USER_ID, accountId).contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(SUCCESS_CODE));
        mockMvc.perform(get("/api/mobile/message/v1/unread-count").header(CustomHeaders.USER_ID, accountId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(0));

        mockMvc.perform(post("/api/mobile/message/v1/read-all").header(CustomHeaders.USER_ID, accountId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(SUCCESS_CODE))
                .andExpect(jsonPath("$.data").isNumber());

        mockMvc.perform(delete("/api/mobile/message/v1/" + messageId).header(CustomHeaders.USER_ID, accountId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(SUCCESS_CODE));
        mockMvc.perform(get("/api/mobile/message/v1/page").header(CustomHeaders.USER_ID, accountId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items.length()").value(0));

        mockMvc.perform(get("/api/mobile/message/v1/" + messageId)
                        .header(CustomHeaders.USER_ID, "acc-" + UUID.randomUUID()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(NOT_FOUND_CODE));
    }

    @Test
    @DisplayName("历史自造身份头 X-Account-Id 不再被识别（不产生 200 数据）")
    void legacyHeaderIsIgnored() throws Exception {
        String accountId = "acc-" + UUID.randomUUID();
        mockMvc.perform(get("/api/mobile/message/v1/unread-count").header("X-Account-Id", accountId))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value(INTERNAL_ERROR_CODE));
    }

    private Long publishedMessage(String accountId, String otherAccount, Instant now) {
        MessageDo message = MessageDo.builder()
                .categoryCode("VEHICLE").title("标题").content("正文")
                .templateCode("MC_REMOTE_OPERATION_RESULT").source(MessageSource.API)
                .targetType(MessageTargetType.LIST).targetAccountIds(List.of(accountId, otherAccount))
                .deepLink("iovapp://message/detail")
                .messageState(MessageState.PUBLISHED).publishTime(now.minusSeconds(5))
                .expireTime(now.plusSeconds(86400)).pushEnabled(false)
                .rowVersion(1).rowValid(true).createTime(now).modifyTime(now)
                .build();
        Long messageId = messageRepository.insert(message);
        messageRecipientRepository.insertIgnoreBatch(List.of(
                MessageRecipientDo.builder().messageId(messageId).accountId(accountId)
                        .rowVersion(1).rowValid(true).createTime(now).modifyTime(now).build(),
                MessageRecipientDo.builder().messageId(messageId).accountId(otherAccount)
                        .rowVersion(1).rowValid(true).createTime(now).modifyTime(now).build()));
        return messageId;
    }

}
