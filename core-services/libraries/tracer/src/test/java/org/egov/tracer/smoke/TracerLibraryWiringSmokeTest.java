package org.egov.tracer.smoke;

import org.egov.tracer.config.TracerConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.web.client.RestTemplate;

import static org.junit.jupiter.api.Assertions.assertNotNull;

@SpringBootTest(classes = TracerLibraryWiringSmokeTest.TestApplication.class)
class TracerLibraryWiringSmokeTest {

    @Autowired
    @Qualifier("logAwareRestTemplate")
    private RestTemplate logAwareRestTemplate;

    @SpringBootApplication
    @Import(TracerConfiguration.class)
    static class TestApplication {
    }

    @Test
    void tracerBeansWireInSpringContext() {
        assertNotNull(logAwareRestTemplate);
    }
}