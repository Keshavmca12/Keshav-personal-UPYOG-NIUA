package org.upyog.family.persistence.repository;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.egov.tracer.model.ServiceCallException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link ServiceRequestRepository} HTTP client wrapper.
 */
@ExtendWith(MockitoExtension.class)
class ServiceRequestRepositoryTest {

    @Mock
    private RestTemplate restTemplate;

    private ServiceRequestRepository repository;

    @BeforeEach
    void setUp() {
        repository = new ServiceRequestRepository(new ObjectMapper(), restTemplate);
    }

    @Test
    @DisplayName("fetchResult posts request and returns typed response")
  void fetchResult_PostSuccess() {
        when(restTemplate.postForObject(eq("http://svc/post"), eq(Map.of("k", "v")), eq(Map.class)))
                .thenReturn(Map.of("ok", true));

        Map<?, ?> response = (Map<?, ?>) repository.fetchResult("http://svc/post", Map.of("k", "v"));

        assertEquals(true, response.get("ok"));
    }

    @Test
    @DisplayName("fetchResult with StringBuilder uri delegates to string uri overload")
    void fetchResult_StringBuilderUri() {
        when(restTemplate.postForObject(eq("http://svc/post"), eq("body"), eq(Map.class)))
                .thenReturn(Map.of("status", "done"));

        Map<?, ?> response = (Map<?, ?>) repository.fetchResult(new StringBuilder("http://svc/post"), "body");
        assertEquals("done", response.get("status"));
    }

    @Test
    @DisplayName("fetchResult wraps HttpClientErrorException as ServiceCallException")
    void fetchResult_HttpError() {
        when(restTemplate.postForObject(eq("http://svc/fail"), eq(null), eq(Map.class)))
                .thenThrow(new HttpClientErrorException(HttpStatus.BAD_REQUEST, "bad", "err-body".getBytes(), StandardCharsets.UTF_8));

        assertThrows(ServiceCallException.class, () -> repository.fetchResult("http://svc/fail", null));
    }

    @Test
    @DisplayName("getResult wraps generic failures as ServiceCallException")
    void getResult_GenericError() {
        when(restTemplate.getForObject(eq("http://svc/get"), eq(Map.class)))
                .thenThrow(new RuntimeException("network"));

        assertThrows(ServiceCallException.class, () -> repository.getResult("http://svc/get", Map.class));
    }

    @Test
    @DisplayName("constructor with null mapper creates default ObjectMapper")
    void constructor_NullMapper() {
        ServiceRequestRepository repo = new ServiceRequestRepository(null, restTemplate);
        when(restTemplate.getForObject(eq("http://svc/ping"), eq(Map.class)))
                .thenReturn(Map.of("pong", 1));
        Map<?, ?> out = repo.getResult("http://svc/ping", Map.class);
        assertEquals(1, out.get("pong"));
    }
}