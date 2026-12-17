package org.egov.tracer.config;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TracerPropertiesTest {

    @Test
    void gettersAndSettersCoverConfigurationFlags() {
        TracerProperties properties = new TracerProperties();
        properties.setRequestLoggingEnabled(true);
        properties.setKafkaMessageLoggingEnabled(true);
        properties.setRestTemplateDetailedLoggingEnabled(true);
        properties.setErrorsPublish(true);
        properties.setErrorsTopic("errors");
        properties.setErrorDetailsTopic("details");
        properties.setFilterSkipPattern("/skip");
        properties.setShouldPublishErrorDetailsFlag(true);

        assertTrue(properties.isRequestLoggingEnabled());
        assertTrue(properties.isKafkaMessageLoggingEnabled());
        assertTrue(properties.isRestTemplateDetailedLoggingEnabled());
        assertTrue(properties.isErrorsPublish());
        assertEquals("errors", properties.getErrorsTopic());
        assertEquals("details", properties.getErrorDetailsTopic());
        assertEquals("/skip", properties.getFilterSkipPattern());
        assertTrue(properties.isShouldPublishErrorDetailsFlag());
    }
}