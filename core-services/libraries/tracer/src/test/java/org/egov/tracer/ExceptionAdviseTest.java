package org.egov.tracer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.exc.InvalidFormatException;
import org.egov.tracer.config.TracerProperties;
import org.egov.tracer.http.filters.MultiReadRequestWrapper;
import org.egov.tracer.kafka.ErrorQueueProducer;
import org.egov.tracer.model.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.BindException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.client.ResourceAccessException;

import java.nio.charset.StandardCharsets;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ExceptionAdviseTest {

    @Mock
    private ErrorQueueProducer errorQueueProducer;

    private TracerProperties tracerProperties;
    private ExceptionAdvise exceptionAdvise;

    @BeforeEach
    void setUp() {
        tracerProperties = new TracerProperties();
        tracerProperties.setErrorsPublish(false);
        tracerProperties.setShouldPublishErrorDetailsFlag(false);
        exceptionAdvise = new ExceptionAdvise(errorQueueProducer, tracerProperties);
        ReflectionTestUtils.setField(exceptionAdvise, "provideExceptionInDetails", false);
    }

    @Test
    void handlesMediaTypeNotSupported() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setContentType("text/plain");
        ResponseEntity<Object> response = exceptionAdvise.exceptionHandler(request,
                new HttpMediaTypeNotSupportedException("application/xml"));
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        ErrorRes body = (ErrorRes) response.getBody();
        assertEquals("UnsupportedMediaType", body.getErrors().get(0).getId());
        assertTrue(body.getErrors().get(0).getCode().contains("text/plain"));
    }

    @Test
    void handlesResourceAccessException() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        ResponseEntity<Object> response = exceptionAdvise.exceptionHandler(request, new ResourceAccessException("down"));
        ErrorRes body = (ErrorRes) response.getBody();
        assertEquals("ResourceAccessError", body.getErrors().get(0).getCode());
    }

    @Test
    void handlesCustomExceptionWithMap() {
        Map<String, String> errors = Map.of("E1", "m1");
        MockHttpServletRequest request = new MockHttpServletRequest();
        ResponseEntity<Object> response = exceptionAdvise.exceptionHandler(request, new CustomException(errors));
        ErrorRes body = (ErrorRes) response.getBody();
        assertEquals(1, body.getErrors().size());
        assertEquals("E1", body.getErrors().get(0).getCode());
    }

    @Test
    void handlesCustomExceptionWithCodeAndMessage() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        ResponseEntity<Object> response = exceptionAdvise.exceptionHandler(request,
                new CustomException("CODE", "message"));
        ErrorRes body = (ErrorRes) response.getBody();
        assertEquals("CODE", body.getErrors().get(0).getCode());
    }

    @Test
    void handlesServiceCallExceptionWithErrorJson() {
        String errorJson = "{\"Errors\":[{\"code\":\"X\",\"message\":\"Y\"}]}";
        MockHttpServletRequest request = new MockHttpServletRequest();
        ResponseEntity<Object> response = exceptionAdvise.exceptionHandler(request,
                new ServiceCallException(errorJson));
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertTrue(response.getBody() instanceof Map);
    }

    @Test
    void handlesMissingServletRequestParameter() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        ResponseEntity<Object> response = exceptionAdvise.exceptionHandler(request,
                new MissingServletRequestParameterException("id", "String"));
        ErrorRes body = (ErrorRes) response.getBody();
        assertEquals("id", body.getErrors().get(0).getParams().get(0));
    }

    @Test
    void handlesGenericExceptionAsUnhandled() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        ResponseEntity<Object> response = exceptionAdvise.exceptionHandler(request, new IllegalStateException("boom"));
        ErrorRes body = (ErrorRes) response.getBody();
        assertEquals("IllegalStateException", body.getErrors().get(0).getId());
        assertEquals("An unhandled exception occurred on the server", body.getErrors().get(0).getCode());
    }

    @Test
    void readsBodyFromMultiReadRequestWrapper() {
        byte[] json = "{\"RequestInfo\":{\"correlationId\":\"c1\"}}".getBytes(StandardCharsets.UTF_8);
        MockHttpServletRequest base = new MockHttpServletRequest();
        base.setMethod("POST");
        base.setContentType("application/json");
        base.setContent(json);
        MultiReadRequestWrapper wrapper = new MultiReadRequestWrapper(base);
        ResponseEntity<Object> response = exceptionAdvise.exceptionHandler(wrapper, new RuntimeException("x"));
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
    }

    @Test
    void publishesErrorDetailsWhenEnabled() {
        tracerProperties.setShouldPublishErrorDetailsFlag(true);
        MockHttpServletRequest request = new MockHttpServletRequest();
        exceptionAdvise.exceptionHandler(request, new RuntimeException("fail"));
        verify(errorQueueProducer).sendErrorDetails(anyList());
    }

    @Test
    void errorDetailsHandlerEnrichesAndSends() {
        ErrorDetail detail = new ErrorDetail();
        ApiDetails apiDetails = new ApiDetails();
        apiDetails.setUrl("http://localhost/test");
        detail.setApiDetails(apiDetails);
        ErrorEntity entity = new ErrorEntity();
        entity.setException(new RuntimeException("e"));
        detail.setErrors(List.of(entity));

        exceptionAdvise.exceptionHandler(List.of(detail));

        ArgumentCaptor<List<ErrorDetailDTO>> captor = ArgumentCaptor.forClass(List.class);
        verify(errorQueueProducer).sendErrorDetails(captor.capture());
        assertEquals(Status.PENDING, captor.getValue().get(0).getStatus());
        assertNotNull(captor.getValue().get(0).getUuid());
    }

    @Test
    void sendErrorMessagePublishesWhenErrorsPublishEnabled() {
        tracerProperties.setErrorsPublish(true);
        exceptionAdvise.sendErrorMessage("{}", new RuntimeException("m"), "http://src", true);
        verify(errorQueueProducer).sendMessage(any(ErrorQueueContract.class));
    }

    @Test
    void handlesJsonMappingExceptionCause() {
        InvalidFormatException cause = mock(InvalidFormatException.class);
        HttpMessageNotReadableException ex = new HttpMessageNotReadableException(
                "Can not deserialize instance of java.lang.String [\"fieldName\"]", cause);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setContentType("application/json");
        ResponseEntity<Object> response = exceptionAdvise.exceptionHandler(request, ex);
        ErrorRes body = (ErrorRes) response.getBody();
        assertEquals("JsonMappingException", body.getErrors().get(0).getCode());
    }

    @Test
    void handlesCustomBindingResultException() {
        BeanPropertyBindingResult bindingResult = new BeanPropertyBindingResult(new Object(), "target");
        bindingResult.reject("c", "m");
        MockHttpServletRequest request = new MockHttpServletRequest();
        ResponseEntity<Object> response = exceptionAdvise.exceptionHandler(request,
                new CustomBindingResultExceprion(bindingResult));
        ErrorRes body = (ErrorRes) response.getBody();
        assertFalse(body.getErrors().isEmpty());
    }

    @Test
    void handlesBindException() {
        Object target = new Object();
        BeanPropertyBindingResult bindingResult = new BeanPropertyBindingResult(target, "target");
        bindingResult.reject("code1", "default");
        BindException bindException = new BindException(bindingResult);
        MockHttpServletRequest request = new MockHttpServletRequest();
        ResponseEntity<Object> response = exceptionAdvise.exceptionHandler(request, bindException);
        ErrorRes body = (ErrorRes) response.getBody();
        assertFalse(body.getErrors().isEmpty());
    }
}