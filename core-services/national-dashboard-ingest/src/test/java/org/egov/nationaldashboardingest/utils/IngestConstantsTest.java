package org.egov.nationaldashboardingest.utils;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class IngestConstantsTest {

    @Test
    void exposesExpectedKeys() throws Exception {
        assertEquals("metrics", IngestConstants.METRICS);
        assertEquals("/_bulk", IngestConstants.BULK_ENDPOINT);
        var ctor = IngestConstants.class.getDeclaredConstructor();
        ctor.setAccessible(true);
        assertNotNull(ctor.newInstance());
    }
}