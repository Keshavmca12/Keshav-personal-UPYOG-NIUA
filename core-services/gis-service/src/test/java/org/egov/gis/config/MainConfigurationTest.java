package org.egov.gis.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestTemplate;

import static org.assertj.core.api.Assertions.assertThat;

public class MainConfigurationTest {

    @Test
    public void restTemplateAndObjectMapper_areConfigured() {
        MainConfiguration configuration = new MainConfiguration();
        ReflectionTestUtils.setField(configuration, "timeZone", "UTC");
        configuration.initialize();

        RestTemplate restTemplate = configuration.restTemplate();
        ObjectMapper objectMapper = configuration.objectMapper();

        assertThat(restTemplate).isNotNull();
        assertThat(objectMapper).isNotNull();
        assertThat(restTemplate.getMessageConverters()).isNotEmpty();
    }
}