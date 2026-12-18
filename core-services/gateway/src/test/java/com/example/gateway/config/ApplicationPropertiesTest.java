package com.example.gateway.config;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(classes = ApplicationProperties.class)
@TestPropertySource(properties = {
        "egov.auth-service-host=http://localhost:8081/",
        "egov.auth-service-uri=user/_details",
        "egov.user.search.path=/user/v1/_search",
        "spring.data.redis.default.replenishRate=7",
        "spring.data.redis.default.burstCapacity=11",
        "egov.authorize.access.control.host=http://localhost:8092/",
        "egov.authorize.access.control.uri=access/v1/actions/_authorize",
        "egov.encrypted-endpoints-list=/a,/b",
        "egov.open-endpoints-whitelist=/open",
        "egov.mixed-mode-endpoints-whitelist=/mixed"
})
class ApplicationPropertiesTest {

    @Autowired
    private ApplicationProperties properties;

    @Test
    void bindsValuesFromConfiguration() {
        assertThat(properties.getAuthServiceHost()).isEqualTo("http://localhost:8081/");
        assertThat(properties.getAuthUri()).isEqualTo("user/_details");
        assertThat(properties.getUserSearchURI()).contains("/user/v1/_search");
        assertThat(properties.getDefaultReplenishRate()).isEqualTo(7);
        assertThat(properties.getDefaultBurstCapacity()).isEqualTo(11);
        assertThat(properties.getAuthorizationUrl()).contains("access/v1/actions/_authorize");
        assertThat(properties.getEncryptedUrlSet()).containsExactly("/a", "/b");
        assertThat(properties.getOpenEndpointsWhitelist()).containsExactly("/open");
        assertThat(properties.getMixedModeEndpointsWhitelist()).containsExactly("/mixed");
        assertThat(properties.toString()).contains("ApplicationProperties");
    }
}