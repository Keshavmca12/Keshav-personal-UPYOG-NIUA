package org.egov.nationaldashboardingest.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertNotNull;

class NDIConfigurationTest {

    @Test
    void initializeAndJacksonConverter() {
        NDIConfiguration config = new NDIConfiguration();
        ReflectionTestUtils.setField(config, "timeZone", "UTC");
        config.initialize();
        assertNotNull(config.jacksonConverter(new ObjectMapper()));
    }
}