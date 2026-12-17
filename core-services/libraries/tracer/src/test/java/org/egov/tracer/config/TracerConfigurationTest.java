package org.egov.tracer.config;

import org.egov.tracer.http.filters.TracerFilter;
import org.junit.jupiter.api.Test;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.web.client.RestTemplate;

import static org.junit.jupiter.api.Assertions.*;

class TracerConfigurationTest {

    private final TracerConfiguration configuration = new TracerConfiguration();

    @Test
    void createsObjectMapperFactoryBean() {
        TracerProperties properties = new TracerProperties();
        ObjectMapperFactory factory = configuration.objectMapperFactory(properties, new StandardEnvironment());
        assertNotNull(factory.getObjectMapper());
    }

    @Test
    void registersLogAwareRestTemplateWithInterceptor() {
        RestTemplate restTemplate = configuration.logAwareRestTemplate(new TracerProperties());
        assertEquals(1, restTemplate.getInterceptors().size());
    }

    @Test
    void registersTracerFilter() {
        TracerProperties properties = new TracerProperties();
        ObjectMapperFactory factory = configuration.objectMapperFactory(properties, new StandardEnvironment());
        FilterRegistrationBean<TracerFilter> registration = configuration.tracerFilter(factory, properties);
        assertEquals(TracerFilter.class, registration.getFilter().getClass());
        assertEquals(1, registration.getOrder());
    }

    @Test
    void providesNoopTracerByDefault() {
        assertNotNull(configuration.tracer());
    }
}