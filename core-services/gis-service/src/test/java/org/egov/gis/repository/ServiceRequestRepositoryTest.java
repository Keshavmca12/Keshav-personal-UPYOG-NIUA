package org.egov.gis.repository;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.egov.tracer.model.CustomException;
import org.egov.tracer.model.ServiceCallException;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@RunWith(MockitoJUnitRunner.class)
public class ServiceRequestRepositoryTest {

    @Mock
    private RestTemplate restTemplate;

    @Mock
    private ObjectMapper mapper;

    @InjectMocks
    private ServiceRequestRepository repository;

    @Before
    public void setUp() throws Exception {
        when(mapper.writeValueAsString(any())).thenReturn("{}");
    }

    @Test
    public void fetchResult_success_returnsOptional() {
        Map<String, Object> body = new HashMap<>();
        body.put("ok", true);
        when(restTemplate.postForObject(eq("http://example.com"), any(), eq(Map.class))).thenReturn(body);

        Optional<Object> result = repository.fetchResult(new StringBuilder("http://example.com"), body);

        assertThat(result).isPresent();
        assertThat(result.get()).isEqualTo(body);
    }

    @Test
    public void fetchResult_nullResponse_returnsEmptyOptional() {
        when(restTemplate.postForObject(eq("http://example.com"), any(), eq(Map.class))).thenReturn(null);

        assertThat(repository.fetchResult(new StringBuilder("http://example.com"), new HashMap<>())).isEmpty();
    }

    @Test
    public void fetchResult_httpClientError_throwsServiceCallException() {
        HttpClientErrorException ex = new HttpClientErrorException(
                org.springframework.http.HttpStatus.BAD_REQUEST, "bad", "error-body".getBytes(StandardCharsets.UTF_8),
                StandardCharsets.UTF_8);
        when(restTemplate.postForObject(any(String.class), any(), eq(Map.class))).thenThrow(ex);

        assertThatThrownBy(() -> repository.fetchResult(new StringBuilder("http://example.com"), new HashMap<>()))
                .isInstanceOf(ServiceCallException.class);
    }

    @Test
    public void fetchResult_genericException_throwsCustomException() {
        when(restTemplate.postForObject(any(String.class), any(), eq(Map.class)))
                .thenThrow(new IllegalStateException("network"));

        assertThatThrownBy(() -> repository.fetchResult(new StringBuilder("http://example.com"), new HashMap<>()))
                .isInstanceOf(CustomException.class);
    }
}