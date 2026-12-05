package net.hwyz.iov.cloud.edd.umr.service.domain.model.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import net.hwyz.iov.cloud.framework.common.exception.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MsgConfigValidatorMcTest {

    private MsgConfigValidator validator;

    @BeforeEach
    void setUp() {
        validator = new MsgConfigValidator(new ObjectMapper());
    }

    @Test
    @DisplayName("合法 MC：params 声明与 {{key}} 一致")
    void validMc() {
        validator.validateMc("{\"params\":[\"operationName\",\"state\"]}",
                "{{operationName}}结果", "结果：{{state}}");
        assertEquals(List.of("operationName", "state"),
                validator.params("{\"params\":[\"operationName\",\"state\"]}"));
    }

    @Test
    @DisplayName("空 params 数组允许（正文无变量）")
    void emptyParams() {
        validator.validateMc("{\"params\":[]}", "固定标题", "固定正文");
        assertEquals(List.of(), validator.params("{\"params\":[]}"));
    }

    @Test
    @DisplayName("params 缺失/非数组/元素非字符串/键名非法/重复均拒绝")
    void invalidParams() {
        assertThrows(BusinessException.class, () -> validator.validateMc("{}", "t", "c"));
        assertThrows(BusinessException.class, () -> validator.validateMc("{\"params\":\"a\"}", "t", "c"));
        assertThrows(BusinessException.class, () -> validator.validateMc("{\"params\":[1]}", "t", "c"));
        assertThrows(BusinessException.class, () -> validator.validateMc("{\"params\":[\"1bad\"]}", "t", "c"));
        assertThrows(BusinessException.class,
                () -> validator.validateMc("{\"params\":[\"a\",\"a\"]}", "{{a}}", "c"));
    }

    @Test
    @DisplayName("未知根字段与未声明变量拒绝")
    void invalidContent() {
        assertThrows(BusinessException.class,
                () -> validator.validateMc("{\"params\":[],\"extras\":{}}", "t", "c"));
        assertThrows(BusinessException.class,
                () -> validator.validateMc("{\"params\":[]}", "t", "{{unknown}}"));
    }

    @Test
    @DisplayName("按类型分派：MC 走 MC 规则，MP 保持原规则")
    void dispatchByType() {
        validator.validate("MC", "{\"params\":[\"a\"]}", "{{a}}", "正文");
        validator.validate("MP", "{\"isMessage\":true}", "标题", "正文");
        assertThrows(BusinessException.class,
                () -> validator.validate("MC", "{\"isMessage\":true}", "标题", "正文"));
    }

}
