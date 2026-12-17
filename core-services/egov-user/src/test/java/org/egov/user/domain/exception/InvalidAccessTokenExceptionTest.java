package org.egov.user.domain.exception;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class InvalidAccessTokenExceptionTest {

    @Test
    void shouldConstructAndExposeType() {
        InvalidAccessTokenException ex = new InvalidAccessTokenException();
        assertNotNull(ex, "exception instance");
        assertTrue(ex instanceof RuntimeException, "runtime exception type");
    }
}
