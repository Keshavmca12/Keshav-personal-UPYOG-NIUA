package org.egov.wf.repository;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

import java.util.Map;

import org.egov.tracer.model.ServiceCallException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

import com.fasterxml.jackson.databind.ObjectMapper;

@ExtendWith(MockitoExtension.class)
class ServiceRequestRepositoryBranchTest {

  @Mock private RestTemplate restTemplate;

  @Test
  void fetchResultSuccess() {
    ServiceRequestRepository repo = new ServiceRequestRepository(new ObjectMapper(), restTemplate);
    when(restTemplate.postForObject(anyString(), any(), any())).thenReturn(Map.of("k", "v"));
    assertNotNull(repo.fetchResult(new StringBuilder("http://x"), Map.of()));
  }

  @Test
  void fetchResultHttpClientError() {
    ServiceRequestRepository repo = new ServiceRequestRepository(new ObjectMapper(), restTemplate);
    when(restTemplate.postForObject(anyString(), any(), any()))
        .thenThrow(new HttpClientErrorException(org.springframework.http.HttpStatus.BAD_REQUEST, "bad"));
    assertThrows(ServiceCallException.class, () -> repo.fetchResult(new StringBuilder("http://x"), Map.of()));
  }

  @Test
  void fetchResultGenericException() {
    ServiceRequestRepository repo = new ServiceRequestRepository(new ObjectMapper(), restTemplate);
    when(restTemplate.postForObject(anyString(), any(), any())).thenThrow(new RuntimeException("boom"));
    assertNull(repo.fetchResult(new StringBuilder("http://x"), Map.of()));
  }
}