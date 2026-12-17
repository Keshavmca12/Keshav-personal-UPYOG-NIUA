package org.egov.user.domain.exception;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class InvalidNonLoggedInUserUpdatePasswordRequestExceptionTest {

    @Test
    void shouldConstructAndExposeType() {
        InvalidNonLoggedInUserUpdatePasswordRequestException ex = new InvalidNonLoggedInUserUpdatePasswordRequestException(null);
        assertNotNull(ex, "exception instance");
        assertTrue(ex instanceof RuntimeException, "runtime exception type");
    }
}
