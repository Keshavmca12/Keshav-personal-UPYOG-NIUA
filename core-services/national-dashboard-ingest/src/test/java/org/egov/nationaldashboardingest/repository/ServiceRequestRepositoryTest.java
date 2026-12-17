package org.egov.nationaldashboardingest.repository;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.egov.tracer.model.CustomException;
import org.egov.tracer.model.ServiceCallException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ServiceRequestRepositoryTest {

    @Mock
    private RestTemplate restTemplate;
    @Spy
    private ObjectMapper mapper = new ObjectMapper();

    @InjectMocks
    private ServiceRequestRepository serviceRequestRepository;

    @Test
    void fetchResult_success() {
        when(restTemplate.postForObject(anyString(), any(), eq(Map.class))).thenReturn(Map.of("ok", true));
        Optional<Object> result = serviceRequestRepository.fetchResult(new StringBuilder("http://svc"), Map.of());
        assertTrue(result.isPresent());
    }

    @Test
    void fetchResult_httpClientError() {
        when(restTemplate.postForObject(anyString(), any(), eq(Map.class)))
                .thenThrow(HttpClientErrorException.create(org.springframework.http.HttpStatus.BAD_REQUEST, "bad", null, "{}".getBytes(StandardCharsets.UTF_8), StandardCharsets.UTF_8));
        assertThrows(ServiceCallException.class, () -> serviceRequestRepository.fetchResult(new StringBuilder("http://svc"), Map.of()));
    }

    @Test
    void fetchResult_genericException() {
        when(restTemplate.postForObject(anyString(), any(), eq(Map.class))).thenThrow(new RuntimeException("boom"));
        assertThrows(CustomException.class, () -> serviceRequestRepository.fetchResult(new StringBuilder("http://svc"), Map.of()));
    }
}