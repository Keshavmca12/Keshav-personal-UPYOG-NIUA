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
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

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

    @Test
    void verifyCrossStateRequest_unauthorizedUuidThrows() {
        Data data = IngestTestFixtures.validCommonData();
        data.setState("Punjab");
        RequestInfo ri = IngestTestFixtures.requestInfoWithUuid("unknown-uuid", "pg");
        assertThrows(CustomException.class, () -> validator.verifyCrossStateRequest(data, ri));
    }

    @Test
    void verifyCrossStateMasterDataRequest_adaptorRoleSkipsValidation() {
        MasterData md = IngestTestFixtures.validMasterData();
        md.setUlb("other.ulb");
        User user = User.builder().tenantId("pb.citya")
                .roles(List.of(Role.builder().code("NDA_SYSTEM").build())).build();
        var req = IngestTestFixtures.masterDataRequest(md, RequestInfo.builder().userInfo(user).build());
        assertDoesNotThrow(() -> validator.verifyCrossStateMasterDataRequest(req));
    }

    @Test
    void verifyIfDataAlreadyIngested_duplicateInPayload() {
        Data d1 = IngestTestFixtures.validCommonData();
        Data d2 = IngestTestFixtures.validCommonData();
        assertThrows(CustomException.class, () -> validator.verifyIfDataAlreadyIngested(List.of(d1, d2)));
    }

    @Test
    void verifyIfDataAlreadyIngested_replacesColonInWard() {
        Data data = IngestTestFixtures.validCommonData();
        data.setWard("Ward:A");
        when(dataRepository.findIfRecordExists(anyList())).thenReturn(false);
        assertDoesNotThrow(() -> validator.verifyIfDataAlreadyIngested(List.of(data)));
        assertFalse(data.getWard().contains(":"));
    }

    @Test
    void verifyFinancialYear_invalidFormat() {
        MasterData md = IngestTestFixtures.validMasterData();
        md.setFinancialYear("2020");
        assertThrows(CustomException.class, () -> validator.verifyMasterDataStructure(md));
    }

    @Test
    void verifyPropertyType_fetchesFromMdms() {
        Map<String, Object> response = Map.of("MdmsRes", Map.of("tenant", Map.of("propertyType",
                List.of(Map.of("code", "RESIDENTIAL")))));
        when(restTemplate.postForObject(anyString(), any(), eq(Map.class))).thenReturn(response);
        Set<String> codes = validator.verifyPropertyType(IngestTestFixtures.requestInfoWithUuid(IngestTestFixtures.SUPER_UUID, "pg"),
                List.of(IngestTestFixtures.validCommonData()));
        assertTrue(codes.contains("RESIDENTIAL"));
    }

    @Test
    void verifyPaymentChannel_fetchesFromMdms() {
        Map<String, Object> response = Map.of("MdmsRes", Map.of("common-masters", Map.of("PaymentChannel",
                List.of(Map.of("code", "COUNTER")))));
        when(restTemplate.postForObject(anyString(), any(), eq(Map.class))).thenReturn(response);
        Set<String> codes = validator.verifyPaymentChannel(IngestTestFixtures.requestInfoWithUuid(IngestTestFixtures.SUPER_UUID, "pg"),
                List.of(IngestTestFixtures.validCommonData()));
        assertTrue(codes.contains("COUNTER"));
    }

    @Test
    void stateListMDMS_buildsUlbListPerState() {
        Map<String, Object> userResponse = Map.of("MdmsRes", Map.of("tenant", Map.of("nationalInfoUser", List.of(
                Map.of("stateCode", "PB", "emailId", "a@b.com", "NodalOfficerName", "Officer")
        ))));
        Map<String, Object> infoResponse = Map.of("MdmsRes", Map.of("tenant", Map.of("nationalInfo", List.of(
                Map.of("stateCode", "PB", "code", "pb.citya")
        ))));
        when(restTemplate.postForObject(anyString(), any(), eq(Map.class)))
                .thenReturn(userResponse)
                .thenReturn(infoResponse);
        var map = validator.stateListMDMS(IngestTestFixtures.requestInfoWithUuid(IngestTestFixtures.SUPER_UUID, "pg"));
        assertEquals("a@b.com", map.get("PB").get("email"));
        assertEquals(List.of("pb.citya"), map.get("PB").get("ULBs"));
    }

    @Test
    void verifyIfMasterDataAlreadyIngested_whenFoundThrows() {
        when(applicationProperties.getElasticSearchHost()).thenReturn("http://es");
        when(applicationProperties.getMasterDataIndex()).thenReturn("master");
        when(repository.findIfRecordAlreadyExists(any())).thenReturn(1);
        assertThrows(CustomException.class,
                () -> validator.verifyIfMasterDataAlreadyIngested(IngestTestFixtures.validMasterData()));
    }

    @Test
    void toCamelCase_handlesNullAndEmpty() {
        assertNull(IngestValidator.toCamelCase(null));
        assertEquals("", IngestValidator.toCamelCase(""));
    }

    @Test
    void verifyPropertyType_mdmsResourceAccessException() {
        when(restTemplate.postForObject(anyString(), any(), eq(Map.class)))
                .thenThrow(new org.springframework.web.client.ResourceAccessException("down"));
        assertThrows(CustomException.class,
                () -> validator.verifyPropertyType(IngestTestFixtures.requestInfoWithUuid(IngestTestFixtures.SUPER_UUID, "pg"),
                        List.of(IngestTestFixtures.validCommonData())));
    }

    @Test
    void verifyPaymentChannel_mdmsHttpClientError() {
        when(restTemplate.postForObject(anyString(), any(), eq(Map.class)))
                .thenThrow(org.springframework.web.client.HttpClientErrorException.create(
                        org.springframework.http.HttpStatus.BAD_REQUEST, "bad",
                        org.springframework.http.HttpHeaders.EMPTY, new byte[0], null));
        assertThrows(org.egov.tracer.model.ServiceCallException.class,
                () -> validator.verifyPaymentChannel(IngestTestFixtures.requestInfoWithUuid(IngestTestFixtures.SUPER_UUID, "pg"),
                        List.of(IngestTestFixtures.validCommonData())));
    }

    @Test
    void verifyTenant_matchingTenantReturnsTrue() {
        Map<String, Object> mdmsResponse = Map.of("MdmsRes", Map.of("tenant", Map.of("nationalInfo", List.of(
                Map.of("code", "pg.citya", "stateName", "Punjab")
        ))));
        when(restTemplate.postForObject(anyString(), any(), eq(Map.class))).thenReturn(mdmsResponse);
        assertTrue(validator.verifyTenant(IngestTestFixtures.requestInfoWithUuid(IngestTestFixtures.SUPER_UUID, "pg"),
                List.of(IngestTestFixtures.validCommonData())));
    }

    @Test
    void verifyPayment_invalidPaymentChannelReturnsFalse() {
        when(applicationProperties.getNationalDashboardpaymentChannel()).thenReturn(List.of("todaysCollection"));
        Data data = IngestTestFixtures.validCommonData();
        data.setModule("PT");
        data.setMetrics(usageMetrics("paymentChannelType", "UnknownChannel"));
        assertFalse(validator.verifyPayment(data, Set.of("Counter")));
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
}