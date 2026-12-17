package org.egov.user.domain.exception;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class InvalidOtpExceptionTest {

    @Test
    void shouldConstructAndExposeType() {
        InvalidOtpException ex = new InvalidOtpException("msg");
        assertNotNull(ex, "exception instance");
        assertTrue(ex instanceof RuntimeException, "runtime exception type");
    }
}
