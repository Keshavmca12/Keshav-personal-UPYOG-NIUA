package org.egov.user.domain.exception;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class DuplicateUserNameExceptionTest {

    @Test
    void shouldConstructAndExposeType() {
        DuplicateUserNameException ex = new DuplicateUserNameException(org.egov.user.domain.model.UserSearchCriteria.builder().build());
        assertNotNull(ex, "exception instance");
        assertTrue(ex instanceof RuntimeException, "runtime exception type");
    }
}
