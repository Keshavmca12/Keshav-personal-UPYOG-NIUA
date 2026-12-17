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
import org.egov.nationaldashboardingest.web.models.MasterData;
import org.egov.tracer.model.CustomException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.lenient;

@ExtendWith(MockitoExtension.class)
class IngestValidatorExtendedTest {

    @Mock private ApplicationProperties applicationProperties;
    @Mock private ElasticSearchRepository repository;
    @Mock private IngestDataRepository dataRepository;
    @Mock private RestTemplate restTemplate;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final JsonProcessorUtil jsonProcessorUtil = new JsonProcessorUtil();
    private IngestValidator validator;

    @BeforeEach
    void setUp() {
        validator = new IngestValidator(applicationProperties, objectMapper, jsonProcessorUtil, repository,
                dataRepository, restTemplate);
        ReflectionTestUtils.setField(validator, "mdmsHost", "http://mdms/");
        ReflectionTestUtils.setField(validator, "mdmsEndpoint", "v1/_search");
        lenient().when(applicationProperties.getNationalDashboardUser()).thenReturn(IngestTestFixtures.nationalDashboardUsers());
        lenient().when(applicationProperties.getAdaptorIngestSystemRole()).thenReturn("NDA_SYSTEM");
        lenient().when(applicationProperties.getModuleFieldsMapping()).thenReturn(IngestTestFixtures.moduleFieldsMappingCommon());
        lenient().when(applicationProperties.getModuleAllowedGroupByFieldsMapping()).thenReturn(IngestTestFixtures.groupByMappingCommon());
        lenient().when(applicationProperties.getNationalDashboardUsageTypePT()).thenReturn(List.of("todaysCollection"));
        lenient().when(applicationProperties.getNationalDashboardpaymentChannel()).thenReturn(List.of("todaysCollection"));
        lenient().when(applicationProperties.getNationalDashboardpaymentChannelMISC()).thenReturn(List.of("todaysCollection"));
    }

    @Test
    void validateDateFormat_futureDateRejected() {
        Data data = IngestTestFixtures.validCommonData();
        data.setDate(LocalDate.now().plusDays(2).format(DateTimeFormatter.ofPattern("dd-MM-yyyy")));
        assertThrows(CustomException.class, () -> validator.verifyDataStructure(data));
    }

    @Test
    void validateString_singleSeparatorRejected() {
        Data data = IngestTestFixtures.validCommonData();
        data.setWard("-");
        assertThrows(CustomException.class, () -> validator.verifyDataStructure(data));
    }

    @Test
    void validateString_specialCharacterRejected() {
        Data data = IngestTestFixtures.validCommonData();
        data.setRegion("bad#char");
        assertThrows(CustomException.class, () -> validator.verifyDataStructure(data));
    }

    @Test
    void arrayMetric_wrongNodeType() {
        Map<String, Map<String, String>> mapping = new HashMap<>(IngestTestFixtures.moduleFieldsMappingCommon());
        Data data = IngestTestFixtures.validCommonData();
        HashMap<String, Object> metrics = new HashMap<>();
        metrics.put("onboardedUlbsCount", 1);
        metrics.put("liveUlbsCount", "not-an-array");
        data.setMetrics(metrics);
        assertThrows(CustomException.class, () -> validator.verifyDataStructure(data));
    }

    @Test
    void verifyUsage_ptModule_invalidUsageReturnsFalse() {
        Data data = IngestTestFixtures.validCommonData();
        data.setModule("PT");
        HashMap<String, Object> metrics = new HashMap<>();
        HashMap<String, Object> group = new HashMap<>();
        group.put("groupBy", "usageCategory");
        HashMap<String, Object> bucket = new HashMap<>();
        bucket.put("name", "unknownCat");
        bucket.put("value", 1);
        group.put("buckets", List.of(bucket));
        metrics.put("todaysCollection", List.of(group));
        data.setMetrics(metrics);
        assertFalse(validator.verifyUsage(data, Set.of("knownCat")));
    }

    @Test
    void verifyPayment_mcollectUsesMiscChannelList() {
        Data data = IngestTestFixtures.validCommonData();
        data.setModule("MCOLLECT");
        HashMap<String, Object> metrics = new HashMap<>();
        HashMap<String, Object> group = new HashMap<>();
        group.put("groupBy", "paymentChannelType");
        HashMap<String, Object> bucket = new HashMap<>();
        bucket.put("name", "cash");
        bucket.put("value", 1);
        group.put("buckets", List.of(bucket));
        metrics.put("todaysCollection", List.of(group));
        data.setMetrics(metrics);
        assertTrue(validator.verifyPayment(data, Set.of("Cash")));
    }

    @Test
    void verifyCrossStateRequest_matchingStateUuid() {
        Data data = IngestTestFixtures.validCommonData();
        data.setState("Punjab");
        RequestInfo ri = IngestTestFixtures.requestInfoWithUuid(IngestTestFixtures.PUNJAB_UUID, "pg");
        assertDoesNotThrow(() -> validator.verifyCrossStateRequest(data, ri));
    }

    @Test
    void verifyMasterDataStructure_missingMetricField() {
        Map<String, Map<String, String>> masterMap = Map.of("PT", Map.of(
                "snoForMunicipalCorporation", "STRING", "ulbName", "STRING"));
        lenient().when(applicationProperties.getModuleFieldsMapping()).thenReturn(Map.of("PT", masterMap.get("PT")));
        lenient().when(applicationProperties.getMasterModuleFieldsMapping()).thenReturn(masterMap);
        MasterData md = IngestTestFixtures.validMasterData();
        md.setMetrics(new HashMap<>(Map.of("snoForMunicipalCorporation", "1")));
        assertThrows(CustomException.class, () -> validator.verifyMasterDataStructure(md));
    }

    @Test
    void verifyCrossStateMasterDataRequest_nonDotUlbBranch() {
        MasterData md = IngestTestFixtures.validMasterData();
        md.setUlb("pb");
        User user = User.builder().tenantId("pb.amritsar").roles(Collections.emptyList()).build();
        var req = IngestTestFixtures.masterDataRequest(md, RequestInfo.builder().userInfo(user).build());
        assertDoesNotThrow(() -> validator.verifyCrossStateMasterDataRequest(req));
    }
}