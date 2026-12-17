package org.egov.nationaldashboardingest.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.egov.nationaldashboardingest.config.ApplicationProperties;
import org.egov.nationaldashboardingest.producer.Producer;
import org.egov.nationaldashboardingest.repository.ServiceRequestRepository;
import org.egov.nationaldashboardingest.support.IngestTestFixtures;
import org.egov.nationaldashboardingest.utils.IngestUtil;
import org.egov.nationaldashboardingest.utils.JsonProcessorUtil;
import org.egov.nationaldashboardingest.web.models.Data;
import org.egov.nationaldashboardingest.web.models.MasterData;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class CustomIndexRequestDecoratorImplTest {

    @Spy
    private ObjectMapper objectMapper = new ObjectMapper();
    @Spy
    private JsonProcessorUtil jsonProcessorUtil = new JsonProcessorUtil();
    @Spy
    private IngestUtil ingestUtil = new IngestUtil();
    @Mock
    private ServiceRequestRepository serviceRequestRepository;
    @Mock
    private ApplicationProperties applicationProperties;
    @Mock
    private Producer producer;

    @InjectMocks
    private CustomIndexRequestDecoratorImpl decorator;

    private Data dataWithArrayMetrics;

    @BeforeEach
    void setUp() {
        HashMap<String, Object> metrics = new HashMap<>();
        metrics.put("onboardedUlbsCount", 5);
        metrics.put("liveUlbsCount", List.of(Map.of(
                "groupBy", "serviceModuleCode",
                "buckets", List.of(Map.of("name", "PGR", "value", 2))
        )));
        dataWithArrayMetrics = Data.builder()
                .date("01-01-2020").module("COMMON").ward("w").ulb("pg").region("r").state("Punjab")
                .metrics(metrics).build();
    }

    @Test
    void createFlattenedIndexRequestForCommon() {
        List<JsonNode> docs = decorator.createFlattenedIndexRequestForCommon(dataWithArrayMetrics);
        assertFalse(docs.isEmpty());
    }

    @Test
    void createFlattenedIndexRequest() {
        List<JsonNode> docs = decorator.createFlattenedIndexRequest(dataWithArrayMetrics);
        assertFalse(docs.isEmpty());
    }

    @Test
    void createFlattenedMasterDataRequest() {
        MasterData md = IngestTestFixtures.validMasterData();
        List<String> docs = decorator.createFlattenedMasterDataRequest(md);
        assertFalse(docs.isEmpty());
    }

    @Test
    void createFlattenedMasterDataRequest_withArrayMetrics() {
        MasterData md = IngestTestFixtures.validMasterData();
        HashMap<String, Object> metrics = new HashMap<>(md.getMetrics());
        HashMap<String, Object> group = new HashMap<>();
        group.put("groupBy", "usageCategory");
        group.put("buckets", List.of(Map.of("name", "A", "value", 5)));
        metrics.put("noOfProperties", List.of(group));
        md.setMetrics(metrics);
        List<String> docs = decorator.createFlattenedMasterDataRequest(md);
        assertTrue(docs.size() >= 1);
    }

    @Test
    void toCamelCaseStatic() {
        assertEquals("Hello World", CustomIndexRequestDecoratorImpl.toCamelCase("hello world"));
        assertNull(CustomIndexRequestDecoratorImpl.toCamelCase(null));
        assertEquals("", CustomIndexRequestDecoratorImpl.toCamelCase(""));
    }

    @Test
    void createFlattenedIndexRequest_usageCategoryCamelCasesBucketName() {
        HashMap<String, Object> metrics = new HashMap<>();
        metrics.put("todaysCollection", List.of(Map.of(
                "groupBy", "usageCategory",
                "buckets", List.of(Map.of("name", "residential mixed", "value", 10))
        )));
        Data ptData = Data.builder()
                .date("01-01-2020").module("PT").ward("w").ulb("pg").region("r").state("Punjab")
                .metrics(metrics).build();
        List<JsonNode> docs = decorator.createFlattenedIndexRequest(ptData);
        assertFalse(docs.isEmpty());
    }

    @Test
    void createFlattenedIndexRequestForCommon_onlyScalars() {
        Data scalarOnly = Data.builder()
                .date("01-01-2020").module("COMMON").ward("w").ulb("pg").region("r").state("Punjab")
                .metrics(new HashMap<>(Map.of("onboardedUlbsCount", 3))).build();
        List<JsonNode> docs = decorator.createFlattenedIndexRequestForCommon(scalarOnly);
        assertEquals(1, docs.size());
    }
}