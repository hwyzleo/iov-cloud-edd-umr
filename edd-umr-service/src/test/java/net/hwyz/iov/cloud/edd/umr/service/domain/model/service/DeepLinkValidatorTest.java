package net.hwyz.iov.cloud.edd.umr.service.domain.model.service;

import net.hwyz.iov.cloud.edd.umr.service.infrastructure.config.MessageProperties;
import net.hwyz.iov.cloud.framework.common.exception.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DeepLinkValidatorTest {

    private DeepLinkValidator validator;

    @BeforeEach
    void setUp() {
        validator = new DeepLinkValidator(new MessageProperties());
    }

    @Test
    @DisplayName("白名单前缀通过：https、iovapp://")
    void allowed() {
        assertDoesNotThrow(() -> validator.validate(null));
        assertDoesNotThrow(() -> validator.validate(""));
        assertDoesNotThrow(() -> validator.validate("https://app.example.com/message/1"));
        assertDoesNotThrow(() -> validator.validate("iovapp://message/detail?id=1"));
    }

    @Test
    @DisplayName("非白名单 scheme 拒绝")
    void rejectedScheme() {
        assertThrows(BusinessException.class, () -> validator.validate("http://app.example.com/message"));
        assertThrows(BusinessException.class, () -> validator.validate("javascript://alert(1)"));
    }

    @Test
    @DisplayName("空白与超长拒绝")
    void rejectedFormat() {
        assertThrows(BusinessException.class, () -> validator.validate("https://a b.com"));
        assertThrows(BusinessException.class, () -> validator.validate("https://a.com/" + "x".repeat(520)));
    }

}
