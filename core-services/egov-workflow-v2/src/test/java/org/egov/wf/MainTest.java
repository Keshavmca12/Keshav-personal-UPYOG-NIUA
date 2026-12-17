package org.egov.wf;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class MainTest {

    @Test
    void objectMapperBeanConfiguresJacksonFeatures() {
        Main main = new Main();
        ReflectionTestUtils.setField(main, "timeZone", "UTC");
        ObjectMapper mapper = main.objectMapper();
        assertNotNull(mapper);
        assertFalse(mapper.getDeserializationConfig().isEnabled(
                com.fasterxml.jackson.databind.DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES));
    }

    @Test
    void cacheManagerBeanCanBeCreated() {
        Main main = new Main();
        ReflectionTestUtils.setField(main, "workflowExpiry", 15);
        assertNotNull(main.cacheManager());
    }
}