package org.egov.tracer.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

import java.util.TimeZone;

import static org.egov.tracer.constants.TracerConstants.TIME_ZONE_PROPERTY;
import static org.junit.jupiter.api.Assertions.*;

class ObjectMapperFactoryTest {

    @Test
    void appliesConfiguredTimeZone() {
        MockEnvironment environment = new MockEnvironment();
        environment.setProperty(TIME_ZONE_PROPERTY, "Asia/Kolkata");
        ObjectMapperFactory factory = new ObjectMapperFactory(new TracerProperties(), environment);
        ObjectMapper mapper = factory.getObjectMapper();
        assertEquals(TimeZone.getTimeZone("Asia/Kolkata"), mapper.getSerializationConfig().getTimeZone());
    }

    @Test
    void defaultsToUtcWhenPropertyMissing() {
        ObjectMapperFactory factory = new ObjectMapperFactory(new TracerProperties(), new MockEnvironment());
        assertEquals(TimeZone.getTimeZone("UTC"), factory.getObjectMapper().getSerializationConfig().getTimeZone());
    }
}