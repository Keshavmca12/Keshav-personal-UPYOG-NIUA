package org.egov;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ResourcesTest {

    @Test
    void loadsClasspathResourceAndStripsWhitespace() {
        Resources resources = new Resources();
        String content = resources.getFileContents("requestBodyWithCorrelationIdPresentInRequestInfo.json");
        assertTrue(content.contains("correlationId"));
        assertFalse(content.contains("\n"));
    }

    @Test
    void missingResourceThrows() {
        Resources resources = new Resources();
        assertThrows(IllegalArgumentException.class, () -> resources.getFileContents("missing.json"));
    }
}