package org.egov.user.domain.exception;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class InvalidLoggedInUserUpdatePasswordRequestExceptionTest {

    @Test
    void shouldConstructAndExposeType() {
        InvalidLoggedInUserUpdatePasswordRequestException ex = new InvalidLoggedInUserUpdatePasswordRequestException(null);
        assertNotNull(ex, "exception instance");
        assertTrue(ex instanceof RuntimeException, "runtime exception type");
    }
}
