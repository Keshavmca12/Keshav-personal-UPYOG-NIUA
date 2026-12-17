package org.egov.user.web.errorhandlers;

import org.egov.common.contract.request.RequestInfo;
import org.egov.common.contract.response.ErrorResponse;
import org.egov.common.contract.response.ResponseInfo;
import org.egov.user.web.contract.factory.ResponseInfoFactory;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindingResult;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ErrorHandlerTest {
    @Mock private ResponseInfoFactory responseInfoFactory;
    @InjectMocks private ErrorHandler errorHandler;

    @Test void getErrorResponseEntityForMissingRequestInfo() {
        RequestInfo requestInfo = RequestInfo.builder().build();
        BindingResult bindingResult = mock(BindingResult.class);
        when(bindingResult.hasFieldErrors()).thenReturn(false);
        when(responseInfoFactory.createResponseInfoFromRequestInfo(requestInfo, false)).thenReturn(ResponseInfo.builder().status("failed").build());
        ResponseEntity<ErrorResponse> response = errorHandler.getErrorResponseEntityForMissingRequestInfo(bindingResult, requestInfo);
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals(400, response.getBody().getError().getCode());
    }

    @Test void getErrorResponseEntityForMissingParameters() {
        RequestInfo requestInfo = RequestInfo.builder().build();
        BindingResult bindingResult = mock(BindingResult.class);
        when(bindingResult.hasFieldErrors()).thenReturn(false);
        when(responseInfoFactory.createResponseInfoFromRequestInfo(requestInfo, false)).thenReturn(ResponseInfo.builder().status("failed").build());
        ResponseEntity<ErrorResponse> response = errorHandler.getErrorResponseEntityForMissingParameters(bindingResult, requestInfo);
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
    }

    @Test void getResponseEntityForUnexpectedErrors() {
        RequestInfo requestInfo = RequestInfo.builder().build();
        when(responseInfoFactory.createResponseInfoFromRequestInfo(requestInfo, false)).thenReturn(ResponseInfo.builder().status("failed").build());
        ResponseEntity<ErrorResponse> response = errorHandler.getResponseEntityForUnexpectedErrors(requestInfo);
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertEquals(500, response.getBody().getError().getCode());
    }

    @Test
    void getErrorResponseEntity_includesBindingFieldErrors() {
        RequestInfo requestInfo = RequestInfo.builder().build();
        BindingResult bindingResult = mock(BindingResult.class);
        when(bindingResult.hasFieldErrors()).thenReturn(true);
        when(bindingResult.getFieldErrors()).thenReturn(java.util.List.of(new org.springframework.validation.FieldError(
                "obj", "name", "required")));
        when(responseInfoFactory.createResponseInfoFromRequestInfo(requestInfo, false))
                .thenReturn(ResponseInfo.builder().status("failed").build());
        assertEquals(1, errorHandler.getErrorResponseEntityForMissingRequestInfo(bindingResult, requestInfo)
                .getBody().getError().getFields().size());
        assertEquals(1, errorHandler.getErrorResponseEntityForMissingParameters(bindingResult, requestInfo)
                .getBody().getError().getFields().size());
    }
}
