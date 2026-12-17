package org.egov.tracer;

import com.fasterxml.jackson.core.JsonParseException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.egov.tracer.config.TracerProperties;
import org.egov.tracer.http.filters.MultiReadRequestWrapper;
import org.egov.tracer.kafka.ErrorQueueProducer;
import org.egov.tracer.model.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.util.ReflectionTestUtils;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ExceptionAdviseExtendedTest {

    @Mock
    private ErrorQueueProducer errorQueueProducer;

    private TracerProperties tracerProperties;
    private ExceptionAdvise exceptionAdvise;

    @BeforeEach
    void setUp() {
        tracerProperties = new TracerProperties();
        tracerProperties.setErrorsPublish(true);
        exceptionAdvise = new ExceptionAdvise(errorQueueProducer, tracerProperties);
        ReflectionTestUtils.setField(exceptionAdvise, "provideExceptionInDetails", true);
    }

    @Test
    void handlesJsonParseExceptionCause() {
        JsonParseException parseException = new JsonParseException(null, "parse fail\nSource: x; ");
        HttpMessageNotReadableException ex = new HttpMessageNotReadableException("bad json", parseException);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setContentType("application/json");
        ResponseEntity<Object> response = exceptionAdvise.exceptionHandler(request, ex);
        ErrorRes body = (ErrorRes) response.getBody();
        assertEquals("JsonParseException", body.getErrors().get(0).getCode());
        assertNotNull(body.getErrors().get(0).getDescription());
    }

    @Test
    void handlesMissingJsonBodyBranch() {
        HttpMessageNotReadableException ex = new HttpMessageNotReadableException("not json", new RuntimeException("x"));
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setContentType("application/json");
        ResponseEntity<Object> response = exceptionAdvise.exceptionHandler(request, ex);
        assertEquals("MissingJsonException", ((ErrorRes) response.getBody()).getErrors().get(0).getCode());
    }

    @Test
    void preservesExistingErrorDetailIdWhenPresent() {
        tracerProperties.setShouldPublishErrorDetailsFlag(false);
        ErrorDetail detail = new ErrorDetail();
        ApiDetails apiDetails = new ApiDetails();
        apiDetails.setId("existing-id");
        detail.setApiDetails(apiDetails);
        detail.setErrors(List.of(new ErrorEntity()));
        exceptionAdvise.exceptionHandler(List.of(detail));
        verify(errorQueueProducer).sendErrorDetails(any());
    }

    @Test
    void usesPlainRequestBodyWhenNotJsonContentType() {
        byte[] json = "{}".getBytes(StandardCharsets.UTF_8);
        MockHttpServletRequest base = new MockHttpServletRequest();
        base.setMethod("POST");
        base.setContentType("text/plain");
        base.setContent(json);
        exceptionAdvise.exceptionHandler(new MultiReadRequestWrapper(base), new RuntimeException("x"));
        verify(errorQueueProducer, atLeastOnce()).sendMessage(any());
    }
}