package org.egov.nationaldashboardingest.config;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;

class MainConfigurationTest {

    @Test
    void initializeAndBeans() {
        MainConfiguration config = new MainConfiguration();
        ReflectionTestUtils.setField(config, "timeZone", "UTC");
        config.initialize();
        ObjectMapper mapper = config.objectMapper();
        assertFalse(mapper.getDeserializationConfig().isEnabled(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES));
        assertNotNull(config.jacksonConverter(mapper));
    }
}