package org.egov.nationaldashboardingest;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.MapperFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;

class NationalDashboardIngestApplicationTest {

    @Test
    void objectMapperBeanConfiguration() {
        NationalDashboardIngestApplication app = new NationalDashboardIngestApplication();
        ReflectionTestUtils.setField(app, "timeZone", "UTC");
        ObjectMapper mapper = app.objectMapper();
        assertFalse(mapper.getDeserializationConfig().isEnabled(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES));
        assertTrueQuietly(mapper);
    }

    private void assertTrueQuietly(ObjectMapper mapper) {
        org.junit.jupiter.api.Assertions.assertTrue(
                mapper.getDeserializationConfig().isEnabled(MapperFeature.ACCEPT_CASE_INSENSITIVE_PROPERTIES));
    }

    @Test
    void trustSelfSignedSSL_doesNotThrow() {
        assertDoesNotThrow(NationalDashboardIngestApplication::trustSelfSignedSSL);
        assertDoesNotThrow(NationalDashboardIngestApplication::trustSelfSignedSSL);
    }

    @Test
    void objectMapper_multipleCallsConsistent() {
        NationalDashboardIngestApplication app = new NationalDashboardIngestApplication();
        ReflectionTestUtils.setField(app, "timeZone", "Asia/Kolkata");
        var m1 = app.objectMapper();
        var m2 = app.objectMapper();
        assertNotEquals(m1, m2);
        assertEquals("Asia/Kolkata", m1.getSerializationConfig().getTimeZone().getID());
    }
}