package org.egov.user.web.adapters.errors;

import org.egov.common.contract.response.ErrorResponse;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DuplicateUserNameErrorHandlerTest {

    @Test
    void adapt_buildsErrorResponse() {
        DuplicateUserNameErrorHandler handler = new DuplicateUserNameErrorHandler();
        ErrorResponse response = handler.adapt(null);
        assertNotNull(response, "error response");
        assertNotNull(response.getError(), "error body");
        assertTrue(response.getError().getCode() > 0, "HTTP status code");
        assertNotNull(response.getError().getMessage(), "error message");
    }
}
