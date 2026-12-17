package org.egov.user.domain.exception;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class UserDetailsExceptionTest {

    @Test
    void shouldConstructAndExposeType() {
        UserDetailsException ex = new UserDetailsException();
        assertNotNull(ex, "exception instance");
        assertTrue(ex instanceof RuntimeException, "runtime exception type");
    }
}
