package org.egov.nationaldashboardingest.repository;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.egov.nationaldashboardingest.config.ApplicationProperties;
import org.egov.nationaldashboardingest.producer.Producer;
import org.egov.tracer.model.CustomException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ElasticSearchRepositoryTest {

    @Mock
    private RestTemplate restTemplate;
    @Spy
    private ObjectMapper objectMapper = new ObjectMapper();
    @Mock
    private ApplicationProperties applicationProperties;
    @Mock
    private Producer producer;

    @InjectMocks
    private ElasticSearchRepository elasticSearchRepository;

    @BeforeEach
    void setUp() {
        lenient().when(applicationProperties.getElasticSearchHost()).thenReturn("http://localhost:9200");
        lenient().when(applicationProperties.getUserName()).thenReturn("elastic");
        lenient().when(applicationProperties.getPassword()).thenReturn("secret");
        lenient().when(applicationProperties.getIsLegacyVersionES()).thenReturn(false);
        lenient().when(applicationProperties.getMaxDataSizeKafka()).thenReturn(39);
    }

    @Test
    void getESEncodedCredentials_basicAuthPrefix() {
        assertTrue(elasticSearchRepository.getESEncodedCredentials().startsWith("Basic "));
    }

    @Test
    void findIfRecordAlreadyExists_parsesTotal() {
        Map<String, Object> body = Map.of("hits", Map.of("total", 2));
        when(restTemplate.postForEntity(anyString(), any(), eq(Map.class))).thenReturn(ResponseEntity.ok(body));
        assertEquals(2, elasticSearchRepository.findIfRecordAlreadyExists(new StringBuilder("http://es/_search")));
    }

    @Test
    void findIfRecordAlreadyExists_esDown() {
        when(restTemplate.postForEntity(anyString(), any(), eq(Map.class))).thenThrow(new ResourceAccessException("down"));
        assertThrows(CustomException.class, () -> elasticSearchRepository.findIfRecordAlreadyExists(new StringBuilder("http://es")));
    }

    @Test
    void indexFlattenedDataToES_success() {
        when(restTemplate.postForEntity(contains("/_bulk"), any(), eq(Map.class)))
                .thenReturn(ResponseEntity.ok(Map.of("errors", false)));
        elasticSearchRepository.indexFlattenedDataToES(Map.of("idx", List.of("{\"a\":1}")));
        verify(restTemplate).postForEntity(contains("/_bulk"), any(), eq(Map.class));
    }

    @Test
    void indexFlattenedDataToES_legacyMeta() {
        when(applicationProperties.getIsLegacyVersionES()).thenReturn(true);
        when(restTemplate.postForEntity(anyString(), any(), eq(Map.class)))
                .thenReturn(ResponseEntity.ok(Map.of("errors", false)));
        elasticSearchRepository.indexFlattenedDataToES(Map.of("idx", List.of("{\"a\":1}")));
        verify(restTemplate).postForEntity(anyString(), any(), eq(Map.class));
    }

    @Test
    void pushDataToKafkaConnector_smallBatch() throws Exception {
        var node = objectMapper.readTree("{\"a\":1}");
        elasticSearchRepository.pushDataToKafkaConnector(Map.of("idx", List.of(node)));
        verify(producer).push(eq("persist-national-records"), any());
    }

    @Test
    void pushDataToKafkaConnector_chunksLargeBatch() throws Exception {
        when(applicationProperties.getMaxDataSizeKafka()).thenReturn(2);
        var n1 = objectMapper.readTree("{\"a\":1}");
        var n2 = objectMapper.readTree("{\"a\":2}");
        var n3 = objectMapper.readTree("{\"a\":3}");
        elasticSearchRepository.pushDataToKafkaConnector(Map.of("idx", List.of(n1, n2, n3)));
        verify(producer, org.mockito.Mockito.times(2)).push(eq("persist-national-records"), any());
    }

    @Test
    void indexFlattenedDataToES_errorsFlagThrows() {
        Map<String, Object> responseBody = Map.of("body", Map.of("errors", true));
        when(restTemplate.postForEntity(anyString(), any(), eq(Map.class)))
                .thenReturn(ResponseEntity.ok(responseBody));
        assertThrows(CustomException.class,
                () -> elasticSearchRepository.indexFlattenedDataToES(Map.of("idx", List.of("{\"a\":1}"))));
    }

    @Test
    void indexFlattenedDataToES_esDownOnIndex() {
        when(restTemplate.postForEntity(contains("/_bulk"), any(), eq(Map.class)))
                .thenThrow(new ResourceAccessException("down"));
        assertThrows(CustomException.class,
                () -> elasticSearchRepository.indexFlattenedDataToES(Map.of("idx", List.of("{\"a\":1}"))));
    }

    @Test
    void findIfRecordAlreadyExists_genericException() {
        when(restTemplate.postForEntity(anyString(), any(), eq(Map.class))).thenThrow(new RuntimeException("bad"));
        assertThrows(CustomException.class,
                () -> elasticSearchRepository.findIfRecordAlreadyExists(new StringBuilder("http://es")));
    }
}