package org.egov.tracer.http.filters;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.egov.tracer.config.ObjectMapperFactory;
import org.egov.tracer.config.TracerProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.slf4j.MDC;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import jakarta.servlet.ServletException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

import static org.egov.tracer.constants.TracerConstants.CORRELATION_ID_HEADER;
import static org.egov.tracer.constants.TracerConstants.CORRELATION_ID_MDC;
import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class TracerFilterTest {

  @Mock
  private jakarta.servlet.FilterConfig filterConfig;

    private TracerFilter tracerFilter;

    @BeforeEach
    void setUp() {
        TracerProperties properties = new TracerProperties();
        properties.setRequestLoggingEnabled(true);
        ObjectMapperFactory factory = new ObjectMapperFactory(properties, new StandardEnvironment());
        tracerFilter = new TracerFilter(properties, factory);
        MDC.clear();
    }

    @Test
    void extractsCorrelationIdFromHeader() throws ServletException, IOException {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api");
        request.addHeader(CORRELATION_ID_HEADER, "header-id");
        MockHttpServletResponse response = new MockHttpServletResponse();
        tracerFilter.doFilter(request, response, new MockFilterChain());
        assertEquals("header-id", MDC.get(CORRELATION_ID_MDC));
    }

    @Test
    void generatesCorrelationIdWhenMissing() throws ServletException, IOException {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api");
        tracerFilter.doFilter(request, new MockHttpServletResponse(), new MockFilterChain());
        assertNotNull(MDC.get(CORRELATION_ID_MDC));
    }

    @Test
    void readsCorrelationIdFromJsonBody() throws ServletException, IOException {
        String body = "{\"RequestInfo\":{\"correlationId\":\"body-id\"}}";
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api");
        request.setContentType("application/json");
        request.setContent(body.getBytes(StandardCharsets.UTF_8));
        tracerFilter.doFilter(request, new MockHttpServletResponse(), new MockFilterChain());
        assertEquals("body-id", MDC.get(CORRELATION_ID_MDC));
    }

    @Test
    void skipsTracingWhenPatternMatches() throws ServletException, IOException {
        TracerProperties properties = new TracerProperties();
        properties.setFilterSkipPattern("/health.*");
        ObjectMapperFactory factory = new ObjectMapperFactory(properties, new StandardEnvironment());
        TracerFilter skipFilter = new TracerFilter(properties, factory);
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/health/check");
        skipFilter.doFilter(request, new MockHttpServletResponse(), new MockFilterChain());
        assertNull(MDC.get(CORRELATION_ID_MDC));
    }

    @Test
    void readsCorrelationIdFromRequestInfoCamelCase() throws ServletException, IOException {
        String body = "{\"requestInfo\":{\"correlationId\":\"camel-id\"}}";
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api");
        request.setContentType("application/json");
        request.setContent(body.getBytes(StandardCharsets.UTF_8));
        tracerFilter.doFilter(request, new MockHttpServletResponse(), new MockFilterChain());
        assertEquals("camel-id", MDC.get(CORRELATION_ID_MDC));
    }

    @Test
    void logsRequestParamsWhenPresent() throws ServletException, IOException {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api");
        request.setQueryString("q=1");
        request.setContentType("application/json");
        request.setContent("{}".getBytes(StandardCharsets.UTF_8));
        tracerFilter.doFilter(request, new MockHttpServletResponse(), new MockFilterChain());
        assertNotNull(MDC.get(CORRELATION_ID_MDC));
    }

    @Test
    void lifecycleHooksDoNotThrow() {
        tracerFilter.init(filterConfig);
        tracerFilter.destroy();
    }
}