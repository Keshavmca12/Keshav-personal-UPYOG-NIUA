package org.egov.user.web.adapters.errors;

import org.egov.common.contract.response.ErrorResponse;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AtleastOneRoleCodeErrorHandlerTest {

    @Test
    void adapt_buildsErrorResponse() {
        AtleastOneRoleCodeErrorHandler handler = new AtleastOneRoleCodeErrorHandler();
        ErrorResponse response = handler.adapt();
        assertNotNull(response, "error response");
        assertNotNull(response.getError(), "error body");
        assertTrue(response.getError().getCode() > 0, "HTTP status code");
        assertNotNull(response.getError().getMessage(), "error message");
    }
}
