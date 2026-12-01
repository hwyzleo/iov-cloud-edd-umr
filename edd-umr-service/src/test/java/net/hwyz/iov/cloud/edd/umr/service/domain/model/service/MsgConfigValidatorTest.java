package net.hwyz.iov.cloud.edd.umr.service.domain.model.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import net.hwyz.iov.cloud.framework.common.exception.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MsgConfigValidatorTest {

    private MsgConfigValidator validator;

    @BeforeEach
    void setUp() {
        validator = new MsgConfigValidator(new ObjectMapper());
    }

    @Test
    @DisplayName("合法通知+消息配置")
    void validBoth() {
        String result = validator.validate("{\"isNotification\":true,\"isMessage\":true}", "标题", "内容");
        assertEquals("{\"isNotification\":true,\"isMessage\":true}", result);
    }

    @Test
    @DisplayName("仅通知：msgContent 可空")
    void validNotificationOnly() {
        validator.validate("{\"isNotification\":true}", "标题", null);
    }

    @Test
    @DisplayName("仅消息：msgTitle/msgContent 必填")
    void messageRequiresTitleAndContent() {
        assertThrows(BusinessException.class,
                () -> validator.validate("{\"isMessage\":true}", "标题", null));
    }

    @Test
    @DisplayName("非法 JSON / 数组 / 空值拒绝")
    void invalidJson() {
        assertThrows(BusinessException.class, () -> validator.validate(null, "t", "c"));
        assertThrows(BusinessException.class, () -> validator.validate("not-json", "t", "c"));
        assertThrows(BusinessException.class, () -> validator.validate("[]", "t", "c"));
        assertThrows(BusinessException.class, () -> validator.validate("\"text\"", "t", "c"));
    }

    @Test
    @DisplayName("未知根字段拒绝")
    void unknownRootField() {
        assertThrows(BusinessException.class,
                () -> validator.validate("{\"isNotification\":true,\"alert\":\"x\"}", "t", null));
    }

    @Test
    @DisplayName("开关必须为 Boolean 且至少一个 true")
    void booleanSwitches() {
        assertThrows(BusinessException.class,
                () -> validator.validate("{\"isNotification\":\"true\"}", "t", null));
        assertThrows(BusinessException.class,
                () -> validator.validate("{\"isNotification\":false}", "t", "c"));
    }

    @Test
    @DisplayName("extras 结构：键名、数量、值类型")
    void extrasValidation() {
        validator.validate("{\"isMessage\":true,\"extras\":{\"a\":1,\"b\":true,\"c\":null}}", "t", "c");
        assertThrows(BusinessException.class,
                () -> validator.validate("{\"isMessage\":true,\"extras\":{\"1bad\":1}}", "t", "c"));
        assertThrows(BusinessException.class,
                () -> validator.validate("{\"isMessage\":true,\"extras\":{\"a\":{\"b\":1}}}", "t", "c"));
        assertThrows(BusinessException.class,
                () -> validator.validate("{\"isMessage\":true,\"extras\":[]}", "t", "c"));
    }

}
