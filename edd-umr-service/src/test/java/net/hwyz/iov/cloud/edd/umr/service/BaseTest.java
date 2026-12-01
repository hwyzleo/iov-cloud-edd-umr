package net.hwyz.iov.cloud.edd.umr.service;

import net.hwyz.iov.cloud.framework.common.constant.CustomHeaders;
import org.junit.jupiter.api.BeforeAll;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.test.annotation.Rollback;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.Map;

@Rollback
@Transactional
@ActiveProfiles("dev")
@SpringBootTest(properties = {
        "server.port=0",
        "spring.datasource.druid.web-stat-filter.enabled=false",
        "spring.datasource.druid.stat-view-servlet.enabled=false"
})
public class BaseTest {

    protected String vin = "HWYZTEST000000001";

    /**
     * 创建Header
     *
     * @return 测试Header
     */
    protected HttpHeaders newHttpHeader() {
        Map<String, Object> map = new HashMap<>(2);
        map.put(CustomHeaders.CLIENT_ID, "clientId");
        map.put("uid", "uid");
        HttpHeaders headers = new HttpHeaders();
        headers.add(CustomHeaders.CLIENT_ID, "clientId");
        return headers;
    }

    @BeforeAll
    protected static void beforeAll() {
        System.setProperty("nacos.logging.default.config.enabled", "false");
    }

    public static void main(String[] args) {

    }

}
