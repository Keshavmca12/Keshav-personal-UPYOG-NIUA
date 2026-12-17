package org.egov.tracer.http;

import org.egov.tracer.config.TracerProperties;
import org.egov.tracer.constants.TracerConstants;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.mock.http.client.MockClientHttpRequest;
import org.springframework.mock.http.client.MockClientHttpResponse;

import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class RestTemplateLoggingInterceptorTest {

    private RestTemplateLoggingInterceptor interceptor;
    private TracerProperties properties;

    @BeforeEach
    void setUp() {
        properties = new TracerProperties();
        properties.setRestTemplateDetailedLoggingEnabled(true);
        interceptor = new RestTemplateLoggingInterceptor(properties);
        MDC.put(TracerConstants.CORRELATION_ID_MDC, "corr-1");
        MDC.put(TracerConstants.TENANTID_MDC, "t1");
    }

    @Test
    void addsCorrelationAndTenantHeaders() throws IOException {
        MockClientHttpRequest request = new MockClientHttpRequest(HttpMethod.POST, URI.create("http://localhost/api"));
        request.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        ClientHttpRequestExecution execution = mock(ClientHttpRequestExecution.class);
        ClientHttpResponse response = new MockClientHttpResponse("ok".getBytes(StandardCharsets.UTF_8), HttpStatus.OK);
        when(execution.execute(any(), any())).thenReturn(response);

        interceptor.intercept(request, "{}".getBytes(StandardCharsets.UTF_8), execution);
        assertEquals("corr-1", request.getHeaders().getFirst(TracerConstants.CORRELATION_ID_HEADER));
        assertEquals("t1", request.getHeaders().getFirst(TracerConstants.TENANT_ID_HEADER));
    }

    @Test
    void propagatesExecutionException() throws IOException {
        MockClientHttpRequest request = new MockClientHttpRequest(HttpMethod.GET, URI.create("http://localhost/fail"));
        ClientHttpRequestExecution execution = mock(ClientHttpRequestExecution.class);
        when(execution.execute(any(), any())).thenThrow(new IOException("net"));
        assertThrows(IOException.class, () -> interceptor.intercept(request, new byte[0], execution));
    }

    @Test
    void handlesNullResponseBody() throws IOException {
        properties.setRestTemplateDetailedLoggingEnabled(false);
        MockClientHttpRequest request = new MockClientHttpRequest(HttpMethod.GET, URI.create("http://localhost/x"));
        ClientHttpRequestExecution execution = mock(ClientHttpRequestExecution.class);
        ClientHttpResponse response = mock(ClientHttpResponse.class);
        when(response.getBody()).thenReturn(null);
        when(execution.execute(any(), any())).thenReturn(response);
        assertNotNull(interceptor.intercept(request, new byte[0], execution));
    }
}