package net.hwyz.iov.cloud.edd.umr.service.application.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import net.hwyz.iov.cloud.edd.umr.service.application.dto.cmd.TemplateCreateCmd;
import net.hwyz.iov.cloud.edd.umr.service.application.dto.cmd.TemplateTestPushCmd;
import net.hwyz.iov.cloud.edd.umr.service.application.dto.cmd.TemplateUpdateCmd;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.MpMsgTemplateDo;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.service.MsgConfigValidator;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.MessageVo;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.NotificationVo;
import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.PushDispatchOutcome;
import net.hwyz.iov.cloud.edd.umr.service.domain.repository.MpMsgTemplateRepository;
import net.hwyz.iov.cloud.edd.umr.service.domain.repository.PushRecordRepository;
import net.hwyz.iov.cloud.edd.umr.service.infrastructure.ratelimit.TestPushRateLimiter;
import net.hwyz.iov.cloud.framework.common.exception.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TemplateAppServiceTest {

    @Mock
    private MpMsgTemplateRepository templateRepository;
    @Mock
    private PushRecordRepository pushRecordRepository;
    @Mock
    private PushAppService pushAppService;
    @Mock
    private TestPushRateLimiter rateLimiter;

    private TemplateAppService service;

    @BeforeEach
    void setUp() {
        ObjectMapper objectMapper = new ObjectMapper();
        service = new TemplateAppService(templateRepository, pushRecordRepository,
                new MsgConfigValidator(objectMapper), pushAppService, rateLimiter);
    }

    @Test
    @DisplayName("新增模板：合法配置入库并返回主键")
    void createValid() {
        when(templateRepository.existsByCode("TPL_1", null)).thenReturn(false);
        when(templateRepository.save(any())).thenAnswer(invocation -> {
            MpMsgTemplateDo template = invocation.getArgument(0);
            template.statePersistent(11L);
            return true;
        });

        Long id = service.create(createCmd("{\"isNotification\":true,\"isMessage\":true}"));

        assertEquals(11L, id);
        ArgumentCaptor<MpMsgTemplateDo> captor = ArgumentCaptor.forClass(MpMsgTemplateDo.class);
        verify(templateRepository).save(captor.capture());
        assertEquals("MP", captor.getValue().getType());
        assertEquals("{\"isNotification\":true,\"isMessage\":true}", captor.getValue().getMsgConfig());
        assertEquals("operator", captor.getValue().getModifyBy());
    }

    @Test
    @DisplayName("新增模板：code 重复拒绝且不写库")
    void createDuplicate() {
        when(templateRepository.existsByCode("TPL_1", null)).thenReturn(true);
        assertThrows(BusinessException.class, () -> service.create(createCmd("{\"isNotification\":true}")));
        verify(templateRepository, never()).save(any());
    }

    @Test
    @DisplayName("非法 msg_config：4xx 语义拒绝且不写库")
    void createInvalidConfig() {
        assertThrows(BusinessException.class, () -> service.create(createCmd("{\"isNotification\":false}")));
        assertThrows(BusinessException.class, () -> service.create(createCmd("\"not-json\"")));
        verify(templateRepository, never()).save(any());
    }

    @Test
    @DisplayName("type 仅接受 MP")
    void createWrongType() {
        TemplateCreateCmd cmd = createCmd("{\"isNotification\":true}");
        cmd.setType("ALL");
        assertThrows(BusinessException.class, () -> service.create(cmd));
    }

    @Test
    @DisplayName("乐观锁冲突：拒绝覆盖")
    void updateConflict() {
        when(templateRepository.getById(1L)).thenReturn(Optional.of(template()));
        when(templateRepository.existsByCode("TPL_1", 1L)).thenReturn(false);
        when(templateRepository.update(any())).thenReturn(false);

        assertThrows(BusinessException.class, () -> service.update(updateCmd()));
    }

    @Test
    @DisplayName("模板被投递记录引用：整批拒绝删除")
    void deleteReferenced() {
        when(templateRepository.getByIds(List.of(1L))).thenReturn(List.of(template()));
        when(pushRecordRepository.existsByTemplateCode("TPL_1")).thenReturn(true);

        assertThrows(BusinessException.class, () -> service.delete(new Long[]{1L}, "operator"));
        verify(templateRepository, never()).deleteByIds(any(), anyString());
    }

    @Test
    @DisplayName("测试推送：MC 模板明确拒绝且不触发限流与推送")
    void testPushRejectsMcTemplate() {
        MpMsgTemplateDo mcTemplate = MpMsgTemplateDo.builder()
                .id(1L)
                .name("测试模板")
                .code("TPL_MC")
                .type("MC")
                .msgTitle("标题")
                .msgContent("内容")
                .msgConfig("{\"params\":[\"name\"]}")
                .rowVersion(1)
                .rowValid(true)
                .build();
        when(templateRepository.getById(1L)).thenReturn(Optional.of(mcTemplate));

        BusinessException ex = assertThrows(BusinessException.class, () -> service.testPush(testCmd()));

        assertTrue(ex.getMessage().contains("仅推送模板（MP）支持测试推送"));
        verify(rateLimiter, never()).tryAcquire(anyString(), anyString());
        verify(pushAppService, never()).testPush(any(), any());
    }

    @Test
    @DisplayName("测试推送：限流命中拒绝")
    void testPushRateLimited() {
        when(templateRepository.getById(1L)).thenReturn(Optional.of(template()));
        when(rateLimiter.tryAcquire("operator", "TPL_1")).thenReturn(false);

        assertThrows(BusinessException.class, () -> service.testPush(testCmd()));
        verify(pushAppService, never()).testPush(any(), any());
    }

    @Test
    @DisplayName("测试推送：无有效 JPUSH 设备明确失败")
    void testPushNoTarget() {
        when(templateRepository.getById(1L)).thenReturn(Optional.of(template()));
        when(rateLimiter.tryAcquire("operator", "TPL_1")).thenReturn(true);
        when(pushAppService.testPush(any(), eq("1000001"))).thenReturn(PushDispatchOutcome.noTarget());

        assertThrows(BusinessException.class, () -> service.testPush(testCmd()));
    }

    @Test
    @DisplayName("测试推送：通道明确受理才返回成功设备数")
    void testPushSuccess() {
        when(templateRepository.getById(1L)).thenReturn(Optional.of(template()));
        when(rateLimiter.tryAcquire("operator", "TPL_1")).thenReturn(true);
        when(pushAppService.testPush(any(), eq("1000001"))).thenReturn(PushDispatchOutcome.builder()
                .hasValidTarget(true).delivered(true).attempted(2).succeeded(2).build());

        assertEquals(2, service.testPush(testCmd()));
    }

    private TemplateCreateCmd createCmd(String msgConfig) {
        return TemplateCreateCmd.builder()
                .name("测试模板")
                .code("TPL_1")
                .type("MP")
                .msgTitle("标题")
                .msgContent("内容")
                .msgConfig(readTree(msgConfig))
                .description("desc")
                .operator("operator")
                .build();
    }

    private TemplateUpdateCmd updateCmd() {
        return TemplateUpdateCmd.builder()
                .id(1L)
                .rowVersion(1)
                .name("测试模板")
                .code("TPL_1")
                .type("MP")
                .msgTitle("标题")
                .msgContent("内容")
                .msgConfig(readTree("{\"isNotification\":true}"))
                .operator("operator")
                .build();
    }

    private TemplateTestPushCmd testCmd() {
        return TemplateTestPushCmd.builder()
                .templateId(1L)
                .accountId("1000001")
                .operator("operator")
                .build();
    }

    private MpMsgTemplateDo template() {
        return MpMsgTemplateDo.builder()
                .id(1L)
                .name("测试模板")
                .code("TPL_1")
                .type("MP")
                .msgTitle("标题")
                .msgContent("内容")
                .msgConfig("{\"isNotification\":true}")
                .rowVersion(1)
                .rowValid(true)
                .notification(NotificationVo.builder().alert("标题").build())
                .message(MessageVo.builder().title("标题").msgContent("内容").build())
                .build();
    }

    private com.fasterxml.jackson.databind.JsonNode readTree(String json) {
        try {
            return new ObjectMapper().readTree(json);
        } catch (Exception e) {
            throw new IllegalArgumentException(e);
        }
    }

}
