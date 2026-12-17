package org.egov.user.domain.exception;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class InvalidUserCreateExceptionTest {

    @Test
    void shouldConstructAndExposeType() {
        InvalidUserCreateException ex = new InvalidUserCreateException(null);
        assertNotNull(ex, "exception instance");
        assertTrue(ex instanceof RuntimeException, "runtime exception type");
    }
}
