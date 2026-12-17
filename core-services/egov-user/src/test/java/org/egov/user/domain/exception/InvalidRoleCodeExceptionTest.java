package org.egov.user.domain.exception;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class InvalidRoleCodeExceptionTest {

    @Test
    void shouldConstructAndExposeType() {
        InvalidRoleCodeException ex = new InvalidRoleCodeException("msg");
        assertNotNull(ex, "exception instance");
        assertTrue(ex instanceof RuntimeException, "runtime exception type");
    }
}
