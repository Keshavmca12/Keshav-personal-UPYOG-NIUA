package org.egov.user.domain.exception;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PasswordMismatchExceptionTest {

    @Test
    void shouldConstructAndExposeType() {
        PasswordMismatchException ex = new PasswordMismatchException("msg");
        assertNotNull(ex, "exception instance");
        assertTrue(ex instanceof RuntimeException, "runtime exception type");
    }
}
