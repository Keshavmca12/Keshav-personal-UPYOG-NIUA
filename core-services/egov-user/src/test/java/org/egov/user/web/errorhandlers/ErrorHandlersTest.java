package org.egov.user.web.errorhandlers;

import org.egov.common.contract.response.ErrorField;
import org.egov.common.contract.response.ResponseInfo;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ErrorHandlersTest {

    @Test
    void error_builderAndEquals() {
        ErrorField field = ErrorField.builder().code("ERR").field("name").message("invalid").build();
        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put("name", "invalid");
        Error error = Error.builder()
                .code(400)
                .message("Bad request")
                .description("desc")
                .errorFields(List.of(field))
                .fields(fields)
                .build();

        assertEquals(400, error.getCode());
        assertEquals("Bad request", error.getMessage());
        assertEquals("desc", error.getDescription());
        assertEquals(1, error.getErrorFields().size());
        assertEquals("invalid", error.getFields().get("name"));

        Error copy = new Error(400, "Bad request", "desc", List.of(field), new LinkedHashMap<>(error.getFields()));
        assertEquals(error, copy);
        assertTrue(error.toString().contains("Bad request"));
    }

    @Test
    void errorResponse_exposesErrorFields() {
        Error error = Error.builder()
                .code(500)
                .message("failed")
                .errorFields(List.of(ErrorField.builder().code("E").field("f").message("m").build()))
                .build();
        ResponseInfo responseInfo = ResponseInfo.builder().status("failed").build();
        ErrorResponse response = new ErrorResponse(responseInfo, error);

        assertSame(responseInfo, response.getResponseInfo());
        assertSame(error, response.getError());
        assertEquals(1, response.getErrorFields().size());
    }
}