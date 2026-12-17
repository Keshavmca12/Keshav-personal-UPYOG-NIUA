package org.upyog.family.web.advice;

import org.egov.tracer.model.CustomException;
import org.egov.tracer.model.ErrorRes;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.upyog.family.web.contract.state.StateFamilySyncRequest;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class GlobalExceptionHandlerTest {

    private GlobalExceptionHandler handler;

    @BeforeEach
    void setUp() {
        handler = new GlobalExceptionHandler();
    }

    @Test
    @DisplayName("CustomException with errors map returns one Error per entry")
    void handleCustomException_withErrorsMap() {
        CustomException ex = new CustomException(Map.of(
                "INVALID_FAMILY", "Family id is invalid",
                "INVALID_TENANT", "Tenant mismatch"));

        ResponseEntity<ErrorRes> response = handler.handleCustomException(ex);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(2, response.getBody().getErrors().size());
        assertEquals(
                Map.of("INVALID_FAMILY", "Family id is invalid", "INVALID_TENANT", "Tenant mismatch"),
                response.getBody().getErrors().stream()
                        .collect(java.util.stream.Collectors.toMap(
                                org.egov.tracer.model.Error::getCode,
                                org.egov.tracer.model.Error::getMessage)));
    }

    @Test
    @DisplayName("CustomException without errors map falls back to code and message")
    void handleCustomException_withCodeAndMessageOnly() {
        CustomException ex = new CustomException("FAMILY_NOT_FOUND", "No family for id FAM-1");

        ResponseEntity<ErrorRes> response = handler.handleCustomException(ex);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals(1, response.getBody().getErrors().size());
        assertEquals("FAMILY_NOT_FOUND", response.getBody().getErrors().get(0).getCode());
        assertEquals("No family for id FAM-1", response.getBody().getErrors().get(0).getMessage());
    }

    @Test
    @DisplayName("Validation errors map field names to error codes")
    void handleValidationException() throws NoSuchMethodException {
        StateFamilySyncRequest target = new StateFamilySyncRequest();
        BeanPropertyBindingResult bindingResult = new BeanPropertyBindingResult(target, "request");
        bindingResult.addError(new FieldError("request", "stateFamily", "StateFamily cannot be null"));
        MethodParameter parameter = new MethodParameter(
                StateFamilySyncControllerAdviceStub.class.getDeclaredMethod("sync", StateFamilySyncRequest.class), 0);
        MethodArgumentNotValidException ex = new MethodArgumentNotValidException(parameter, bindingResult);

        ResponseEntity<ErrorRes> response = handler.handleValidationException(ex);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("stateFamily", response.getBody().getErrors().get(0).getCode());
        assertEquals("StateFamily cannot be null", response.getBody().getErrors().get(0).getMessage());
    }

    @Test
    @DisplayName("IllegalArgumentException becomes INVALID_ARGUMENT")
    void handleIllegalArgumentException() {
        ResponseEntity<ErrorRes> response = handler.handleIllegalArgumentException(
                new IllegalArgumentException("referenceId or stateFamilyId is required"));

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("INVALID_ARGUMENT", response.getBody().getErrors().get(0).getCode());
        assertEquals("referenceId or stateFamilyId is required", response.getBody().getErrors().get(0).getMessage());
    }

    @Test
    @DisplayName("Unhandled exception with message returns INTERNAL_SERVER_ERROR")
    void handleGeneralException_withMessage() {
        ResponseEntity<ErrorRes> response = handler.handleGeneralException(new RuntimeException("database unavailable"));

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertEquals("INTERNAL_SERVER_ERROR", response.getBody().getErrors().get(0).getCode());
        assertEquals("database unavailable", response.getBody().getErrors().get(0).getMessage());
    }

    @Test
    @DisplayName("Unhandled exception without message uses default family error text")
    void handleGeneralException_withoutMessage() {
        ResponseEntity<ErrorRes> response = handler.handleGeneralException(new RuntimeException());

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertEquals("INTERNAL_SERVER_ERROR", response.getBody().getErrors().get(0).getCode());
        assertEquals("An unexpected error occurred while processing family request",
                response.getBody().getErrors().get(0).getMessage());
    }

    /** Used only to obtain a {@link MethodParameter} for validation handler tests. */
    @SuppressWarnings("unused")
    private static class StateFamilySyncControllerAdviceStub {
        void sync(StateFamilySyncRequest request) {
        }
    }
}