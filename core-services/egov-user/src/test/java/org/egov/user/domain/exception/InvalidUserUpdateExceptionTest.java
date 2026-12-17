package org.egov.user.domain.exception;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class InvalidUserUpdateExceptionTest {

    @Test
    void shouldConstructAndExposeType() {
        InvalidUserUpdateException ex = new InvalidUserUpdateException(null);
        assertNotNull(ex, "exception instance");
        assertTrue(ex instanceof RuntimeException, "runtime exception type");
    }
}
