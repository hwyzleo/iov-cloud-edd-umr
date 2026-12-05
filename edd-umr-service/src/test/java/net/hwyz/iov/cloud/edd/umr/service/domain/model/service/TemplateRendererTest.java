package net.hwyz.iov.cloud.edd.umr.service.domain.model.service;

import net.hwyz.iov.cloud.edd.umr.service.domain.model.valueobject.TemplateRenderResult;
import net.hwyz.iov.cloud.framework.common.exception.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TemplateRendererTest {

    private TemplateRenderer renderer;

    @BeforeEach
    void setUp() {
        renderer = new TemplateRenderer();
    }

    @Test
    @DisplayName("白名单变量渲染标题与正文")
    void render() {
        TemplateRenderResult result = renderer.render("{{operationName}}结果",
                "您的车辆{{operationName}}操作结果：{{state}}。",
                Map.of("operationName", "远程锁车", "state", "SUCCEEDED"),
                List.of("operationName", "state"));
        assertEquals("远程锁车结果", result.getTitle());
        assertEquals("您的车辆远程锁车操作结果：SUCCEEDED。", result.getContent());
    }

    @Test
    @DisplayName("缺少声明变量 / 未声明键均拒绝")
    void rejectInvalidParams() {
        assertThrows(BusinessException.class, () -> renderer.render("{{a}}", "{{b}}",
                Map.of("a", "1"), List.of("a", "b")));
        assertThrows(BusinessException.class, () -> renderer.render("标题", "{{a}}",
                Map.of("a", "1", "c", "2"), List.of("a")));
    }

    @Test
    @DisplayName("非标量参数拒绝")
    void rejectNonScalar() {
        assertThrows(BusinessException.class, () -> renderer.render("标题", "{{a}}",
                Map.of("a", Map.of("b", 1)), List.of("a")));
    }

    @Test
    @DisplayName("渲染后长度超限拒绝")
    void rejectTooLong() {
        assertThrows(BusinessException.class, () -> renderer.render("标题",
                "x".repeat(TemplateRenderer.MAX_CONTENT_LENGTH + 1), Map.of(), List.of()));
    }

    @Test
    @DisplayName("变量提取：去重保序，允许空白")
    void extractVariables() {
        assertEquals(List.of("a", "b"), List.copyOf(renderer.extractVariables("{{ a }} {{b}}{{a}}")));
        assertTrue(renderer.extractVariables("无变量").isEmpty());
    }

    @Test
    @DisplayName("模板正文变量必须已声明")
    void validateContent() {
        renderer.validateContent("{{a}}", "{{b}}", List.of("a", "b"));
        assertThrows(BusinessException.class, () -> renderer.validateContent("{{c}}", "x", List.of("a")));
    }

}
