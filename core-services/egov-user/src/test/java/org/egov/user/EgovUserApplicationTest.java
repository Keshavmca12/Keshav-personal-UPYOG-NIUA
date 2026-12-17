package org.egov.user;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import static org.junit.jupiter.api.Assertions.*;
class EgovUserApplicationTest {
    @Test void beans() {
        EgovUserApplication app = new EgovUserApplication();
        ReflectionTestUtils.setField(app, "timeZone", "UTC");
        ReflectionTestUtils.setField(app, "host", "127.0.0.1");
        app.initialize();
        assertNotNull(app.passwordEncoder());
        assertNotNull(app.objectMapper());
    }
}
