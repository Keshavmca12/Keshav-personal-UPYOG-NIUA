package org.egov.nationaldashboardingest.validators;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.egov.common.contract.request.RequestInfo;
import org.egov.common.contract.request.Role;
import org.egov.common.contract.request.User;
import org.egov.nationaldashboardingest.config.ApplicationProperties;
import org.egov.nationaldashboardingest.repository.ElasticSearchRepository;
import org.egov.nationaldashboardingest.repository.IngestDataRepository;
import org.egov.nationaldashboardingest.support.IngestTestFixtures;
import org.egov.nationaldashboardingest.utils.JsonProcessorUtil;
import org.egov.nationaldashboardingest.web.models.Data;
import org.egov.nationaldashboardingest.web.models.IngestRequest;
import org.egov.nationaldashboardingest.web.models.MasterData;
import org.egov.tracer.model.CustomException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestTemplate;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class IngestValidatorCoverageTest {

    @Mock private ApplicationProperties applicationProperties;
    @Mock private ElasticSearchRepository repository;
    @Mock private IngestDataRepository dataRepository;
    @Mock private RestTemplate restTemplate;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final JsonProcessorUtil jsonProcessorUtil = new JsonProcessorUtil();
    private IngestValidator validator;

    @BeforeEach
    void setUp() {
        validator = new IngestValidator(applicationProperties, objectMapper, jsonProcessorUtil,
                repository, dataRepository, restTemplate);
        ReflectionTestUtils.setField(validator, "mdmsHost", "http://mdms/");
        ReflectionTestUtils.setField(validator, "mdmsEndpoint", "v1/_search");
        lenient().when(applicationProperties.getNationalDashboardUser()).thenReturn(IngestTestFixtures.nationalDashboardUsers());
        lenient().when(applicationProperties.getAdaptorIngestSystemRole()).thenReturn("NDA_SYSTEM");
        lenient().when(applicationProperties.getModuleFieldsMapping()).thenReturn(IngestTestFixtures.moduleFieldsMappingCommon());
        lenient().when(applicationProperties.getModuleAllowedGroupByFieldsMapping()).thenReturn(IngestTestFixtures.groupByMappingCommon());
        lenient().when(applicationProperties.getMaxDataListSize()).thenReturn(5L);
    }

  private HashMap<String, Object> usageMetrics(String groupBy, String bucketName) {
        HashMap<String, Object> bucket = new HashMap<>();
        bucket.put("name", bucketName);
        bucket.put("value", 1);
        HashMap<String, Object> group = new HashMap<>();
        group.put("groupBy", groupBy);
        group.put("buckets", List.of(bucket));
        HashMap<String, Object> metrics = new HashMap<>();
        metrics.put("todaysCollection", List.of(group));
        return metrics;
    }

    @Test
    void verifyUsage_wsModule_resolvesKeys() {
        when(applicationProperties.getNationalDashboardUsageTypeWS()).thenReturn(List.of("waterConnections"));
        Data data = IngestTestFixtures.validCommonData();
        data.setModule("WS");
        data.setMetrics(usageMetrics("usageType", "Residential"));
        assertTrue(validator.verifyUsage(data, Set.of("Residential")));
    }

    @Test
    void verifyUsage_fsmAndFirenoc() {
        when(applicationProperties.getNationalDashboardUsageTypeFSM()).thenReturn(List.of("todaysCollection"));
        when(applicationProperties.getNationalDashboardUsageTypeNOC()).thenReturn(List.of("actualNOCIssued"));
        Data fsm = IngestTestFixtures.validCommonData();
        fsm.setModule("FSM");
        fsm.setMetrics(usageMetrics("usageCategory", "Domestic"));
        assertTrue(validator.verifyUsage(fsm, Set.of("Domestic")));

        Data noc = IngestTestFixtures.validCommonData();
        noc.setModule("FIRENOC");
        noc.setMetrics(usageMetrics("usageType", "Commercial"));
        assertTrue(validator.verifyUsage(noc, Set.of("Commercial")));
    }

    @Test
    void verifyPayment_ptModuleValidChannel() {
        when(applicationProperties.getNationalDashboardpaymentChannel()).thenReturn(List.of("todaysCollection"));
        Data data = IngestTestFixtures.validCommonData();
        data.setModule("PT");
        data.setMetrics(usageMetrics("paymentChannelType", "Counter"));
        assertTrue(validator.verifyPayment(data, Set.of("Counter")));
    }

    @Test
    void verifyPayment_ewasteSkipsValidation() {
        Data data = IngestTestFixtures.validCommonData();
        data.setModule("EWASTE");
        assertTrue(validator.verifyPayment(data, Set.of()));
    }

    @Test
    void validateArrayMetric_badGroupByField() {
        Data data = IngestTestFixtures.validCommonData();
        HashMap<String, Object> metrics = new HashMap<>(data.getMetrics());
        HashMap<String, Object> group = new HashMap<>();
        group.put("groupBy", "unknownField");
        group.put("buckets", List.of(Map.of("name", "PGR", "value", 2)));
        metrics.put("liveUlbsCount", List.of(group));
        data.setMetrics(metrics);
        assertThrows(CustomException.class, () -> validator.verifyDataStructure(data));
    }

    @Test
    void validateArrayMetric_badBucketValueType() {
        Data data = IngestTestFixtures.validCommonData();
        HashMap<String, Object> metrics = new HashMap<>(data.getMetrics());
        HashMap<String, Object> group = new HashMap<>();
        group.put("groupBy", "serviceModuleCode");
        group.put("buckets", List.of(Map.of("name", "PGR", "value", "text")));
        metrics.put("liveUlbsCount", List.of(group));
        data.setMetrics(metrics);
        assertThrows(CustomException.class, () -> validator.verifyDataStructure(data));
    }

    @Test
    void validateString_newlineStrippedBeforeCheck() {
        Data data = IngestTestFixtures.validCommonData();
        data.setRegion("North\nRegion");
        assertDoesNotThrow(() -> validator.verifyDataStructure(data));
    }

    @Test
    void validateDate_invalidSegmentLengths() {
        Data data = IngestTestFixtures.validCommonData();
        data.setDate("1-1-2020");
        assertThrows(CustomException.class, () -> validator.verifyDataStructure(data));
    }

    @Test
    void validateMaxDataListSize_atBoundaryOk() {
        IngestRequest req = IngestRequest.builder()
                .ingestData(Collections.nCopies(5, IngestTestFixtures.validCommonData()))
                .build();
        assertDoesNotThrow(() -> validator.validateMaxDataListSize(req));
    }

    @Test
    void verifyIfDataAlreadyIngested_recordExists() {
        when(dataRepository.findIfRecordExists(anyList())).thenReturn(true);
        assertThrows(CustomException.class,
                () -> validator.verifyIfDataAlreadyIngested(List.of(IngestTestFixtures.validCommonData())));
    }

    @Test
    void verifyMasterDataStructure_withArrayMetric() {
        Map<String, Map<String, String>> masterMap = new HashMap<>();
        masterMap.put("PT", new HashMap<>(Map.of(
                "snoForMunicipalCorporation", "STRING",
                "ulbName", "STRING",
                "date", "STRING",
                "budgetProposedForMunicipalCorporation", "NUMBER",
                "StateGDP", "NUMBER",
                "statePopulation", "NUMBER",
                "stateHousehold", "NUMBER",
                "noOfProperties", "array::NUMBER"
        )));
        when(applicationProperties.getModuleFieldsMapping()).thenReturn(Map.of("PT", masterMap.get("PT")));
        when(applicationProperties.getMasterModuleFieldsMapping()).thenReturn(masterMap);

        MasterData md = IngestTestFixtures.validMasterData();
        HashMap<String, Object> metrics = new HashMap<>(md.getMetrics());
        HashMap<String, Object> group = new HashMap<>();
        group.put("groupBy", "usageCategory");
        group.put("buckets", List.of(Map.of("name", "A", "value", 10)));
        metrics.put("noOfProperties", List.of(group));
        md.setMetrics(metrics);

        assertDoesNotThrow(() -> validator.verifyMasterDataStructure(md));
    }

    @Test
    void verifyCrossStateMasterDataRequest_nonDotUlbMismatch() {
        MasterData md = IngestTestFixtures.validMasterData();
        md.setUlb("other");
        User user = User.builder().tenantId("pb.citya").roles(List.of(Role.builder().code("EMPLOYEE").build())).build();
        var req = IngestTestFixtures.masterDataRequest(md, RequestInfo.builder().userInfo(user).build());
        assertThrows(CustomException.class, () -> validator.verifyCrossStateMasterDataRequest(req));
    }

    @Test
    void verifyTenant_noMatchingTenant() {
        Map<String, Object> mdmsResponse = Map.of("MdmsRes", Map.of("tenant", Map.of("nationalInfo", List.of(
                Map.of("code", "other.city", "stateName", "Other")
        ))));
        when(restTemplate.postForObject(anyString(), any(), eq(Map.class))).thenReturn(mdmsResponse);
        assertFalse(validator.verifyTenant(IngestTestFixtures.requestInfoWithUuid(IngestTestFixtures.SUPER_UUID, "pg"),
                List.of(IngestTestFixtures.validCommonData())));
    }

    @Test
    void stateListMDMS_skipsStatesWithoutEmail() {
        Map<String, Object> userResponse = Map.of("MdmsRes", Map.of("tenant", Map.of("nationalInfoUser", List.of(
                Map.of("stateCode", "PB")
        ))));
        Map<String, Object> infoResponse = Map.of("MdmsRes", Map.of("tenant", Map.of("nationalInfo", List.of())));
        when(restTemplate.postForObject(anyString(), any(), eq(Map.class)))
                .thenReturn(userResponse)
                .thenReturn(infoResponse);
        assertTrue(validator.stateListMDMS(IngestTestFixtures.requestInfoWithUuid(IngestTestFixtures.SUPER_UUID, "pg")).isEmpty());
    }
}