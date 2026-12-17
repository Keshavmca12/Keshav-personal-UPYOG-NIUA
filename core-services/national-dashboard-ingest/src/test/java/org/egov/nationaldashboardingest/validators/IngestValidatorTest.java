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
import org.egov.nationaldashboardingest.web.models.IngestAckData;
import org.egov.nationaldashboardingest.web.models.IngestRequest;
import org.egov.nationaldashboardingest.web.models.MasterData;
import org.egov.nationaldashboardingest.web.models.MasterDataRequest;
import org.egov.tracer.model.CustomException;
import org.egov.tracer.model.ServiceCallException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

import java.nio.charset.StandardCharsets;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class IngestValidatorTest {

    @Mock
    private ApplicationProperties applicationProperties;
    @Mock
    private ElasticSearchRepository repository;
    @Mock
    private IngestDataRepository dataRepository;
    @Mock
    private RestTemplate restTemplate;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final JsonProcessorUtil jsonProcessorUtil = new JsonProcessorUtil();
    private IngestValidator ingestValidator;

    @BeforeEach
    void setUp() {
        ingestValidator = new IngestValidator(applicationProperties, objectMapper, jsonProcessorUtil,
                repository, dataRepository, restTemplate);
        ReflectionTestUtils.setField(ingestValidator, "mdmsHost", "http://mdms/");
        ReflectionTestUtils.setField(ingestValidator, "mdmsEndpoint", "v1/_search");
        lenient().when(applicationProperties.getNationalDashboardUser()).thenReturn(IngestTestFixtures.nationalDashboardUsers());
        lenient().when(applicationProperties.getAdaptorIngestSystemRole()).thenReturn("NDA_SYSTEM");
        lenient().when(applicationProperties.getModuleFieldsMapping()).thenReturn(IngestTestFixtures.moduleFieldsMappingCommon());
        lenient().when(applicationProperties.getModuleAllowedGroupByFieldsMapping()).thenReturn(IngestTestFixtures.groupByMappingCommon());
        lenient().when(applicationProperties.getMaxDataListSize()).thenReturn(200L);
        lenient().when(applicationProperties.getElasticSearchHost()).thenReturn("http://es");
        lenient().when(applicationProperties.getMasterDataIndex()).thenReturn("master-data-index");
    }

    @Test
    void toCamelCase_handlesNullEmptyAndSpaces() {
        assertNull(IngestValidator.toCamelCase(null));
        assertEquals("", IngestValidator.toCamelCase(""));
        assertEquals("New York", IngestValidator.toCamelCase("new york"));
    }

    @Test
    void verifyCrossStateRequest_allowsSuperUuid() {
        Data data = IngestTestFixtures.validCommonData();
        RequestInfo ri = IngestTestFixtures.requestInfoWithUuid(IngestTestFixtures.SUPER_UUID, "pb.city");
        assertDoesNotThrow(() -> ingestValidator.verifyCrossStateRequest(data, ri));
    }

    @Test
    void verifyCrossStateRequest_rejectsWrongState() {
        Data data = IngestTestFixtures.validCommonData();
        RequestInfo ri = IngestTestFixtures.requestInfoWithUuid("other-uuid", "pb.city");
        assertThrows(CustomException.class, () -> ingestValidator.verifyCrossStateRequest(data, ri));
    }

    @Test
    void verifyCrossStateMasterDataRequest_adaptorRoleSkips() {
        MasterData md = IngestTestFixtures.validMasterData();
        User user = User.builder().tenantId("pb.other").roles(List.of(Role.builder().code("NDA_SYSTEM").build())).build();
        MasterDataRequest req = MasterDataRequest.builder().masterData(md)
                .requestInfo(RequestInfo.builder().userInfo(user).build()).build();
        assertDoesNotThrow(() -> ingestValidator.verifyCrossStateMasterDataRequest(req));
    }

    @Test
    void verifyCrossStateMasterDataRequest_dotUlbMismatch() {
        MasterData md = IngestTestFixtures.validMasterData();
        md.setUlb("pb.other.city");
        User user = User.builder().tenantId("pb.citya").roles(Collections.emptyList()).build();
        MasterDataRequest req = MasterDataRequest.builder().masterData(md)
                .requestInfo(RequestInfo.builder().userInfo(user).build()).build();
        assertThrows(CustomException.class, () -> ingestValidator.verifyCrossStateMasterDataRequest(req));
    }

    @Test
    void verifyDataStructure_validCommon() {
        assertDoesNotThrow(() -> ingestValidator.verifyDataStructure(IngestTestFixtures.validCommonData()));
    }

    @Test
    void verifyDataStructure_unknownModule() {
        Data data = IngestTestFixtures.validCommonData();
        data.setModule("UNKNOWN");
        assertThrows(CustomException.class, () -> ingestValidator.verifyDataStructure(data));
    }

    @Test
    void verifyDataStructure_invalidDate() {
        Data data = IngestTestFixtures.validCommonData();
        data.setDate("2020-01-01");
        assertThrows(CustomException.class, () -> ingestValidator.verifyDataStructure(data));
    }

    @Test
    void verifyDataStructure_numericStringField() {
        Data data = IngestTestFixtures.validCommonData();
        data.setUlb("12345");
        assertThrows(CustomException.class, () -> ingestValidator.verifyDataStructure(data));
    }

    @Test
    void verifyDataStructure_wardColonReplaced() {
        Data data = IngestTestFixtures.validCommonData();
        data.setWard("Ward:A");
        ingestValidator.verifyDataStructure(data);
        assertEquals("Ward A", data.getWard());
    }

    @Test
    void verifyMasterDataStructure_valid() {
        Map<String, Map<String, String>> masterMap = new HashMap<>();
        masterMap.put("PT", Map.of(
                "snoForMunicipalCorporation", "STRING",
                "ulbName", "STRING",
                "date", "STRING",
                "budgetProposedForMunicipalCorporation", "NUMBER",
                "StateGDP", "NUMBER",
                "statePopulation", "NUMBER",
                "stateHousehold", "NUMBER",
                "noOfProperties", "NUMBER"
        ));
        when(applicationProperties.getModuleFieldsMapping()).thenReturn(Map.of("PT", masterMap.get("PT")));
        when(applicationProperties.getMasterModuleFieldsMapping()).thenReturn(masterMap);

        assertDoesNotThrow(() -> ingestValidator.verifyMasterDataStructure(IngestTestFixtures.validMasterData()));
    }

    @Test
    void verifyMasterDataStructure_badFinancialYear() {
        MasterData md = IngestTestFixtures.validMasterData();
        md.setFinancialYear("bad");
        assertThrows(CustomException.class, () -> ingestValidator.verifyMasterDataStructure(md));
    }

    @Test
    void validateMaxDataListSize_exceeds() {
        IngestRequest req = IngestRequest.builder().ingestData(Collections.nCopies(201, IngestTestFixtures.validCommonData())).build();
        assertThrows(CustomException.class, () -> ingestValidator.validateMaxDataListSize(req));
    }

    @Test
    void verifyIfDataAlreadyIngested_success() {
        when(dataRepository.findIfRecordExists(anyList())).thenReturn(false);
        IngestAckData ack = ingestValidator.verifyIfDataAlreadyIngested(List.of(IngestTestFixtures.validCommonData()));
        assertNotNull(ack.getAckEntities());
        assertEquals(1, ack.getAckEntities().size());
    }

    @Test
    void verifyIfDataAlreadyIngested_duplicateInPayload() {
        Data d = IngestTestFixtures.validCommonData();
        assertThrows(CustomException.class, () -> ingestValidator.verifyIfDataAlreadyIngested(List.of(d, d)));
    }

    @Test
    void verifyIfMasterDataAlreadyIngested_whenFound() {
        when(repository.findIfRecordAlreadyExists(any())).thenReturn(1);
        assertThrows(CustomException.class, () -> ingestValidator.verifyIfMasterDataAlreadyIngested(IngestTestFixtures.validMasterData()));
    }

    @Test
    void verifyTenant_validMatch() {
        Map<String, Object> mdmsResponse = Map.of("MdmsRes", Map.of("tenant", Map.of("nationalInfo", List.of(
                Map.of("code", "pg.citya", "stateName", "Punjab")
        ))));
        when(restTemplate.postForObject(anyString(), any(), eq(Map.class))).thenReturn(mdmsResponse);
        RequestInfo ri = IngestTestFixtures.requestInfoWithUuid(IngestTestFixtures.SUPER_UUID, "pg");
        assertTrue(ingestValidator.verifyTenant(ri, List.of(IngestTestFixtures.validCommonData())));
    }

    @Test
    void verifyTenant_resourceAccessException() {
        when(restTemplate.postForObject(anyString(), any(), eq(Map.class))).thenThrow(new ResourceAccessException("down"));
        assertThrows(CustomException.class, () -> ingestValidator.verifyTenant(
                IngestTestFixtures.requestInfoWithUuid(IngestTestFixtures.SUPER_UUID, "pg"),
                List.of(IngestTestFixtures.validCommonData())));
    }

    @Test
    void verifyPropertyType_httpClientError() {
        when(restTemplate.postForObject(anyString(), any(), eq(Map.class)))
                .thenThrow(HttpClientErrorException.create(org.springframework.http.HttpStatus.BAD_REQUEST, "bad", null, "{}".getBytes(StandardCharsets.UTF_8), StandardCharsets.UTF_8));
        assertThrows(ServiceCallException.class, () -> ingestValidator.verifyPropertyType(
                IngestTestFixtures.requestInfoWithUuid(IngestTestFixtures.SUPER_UUID, "pg"), List.of()));
    }

    @Test
    void verifyUsage_commonModuleSkipsValidation() {
        Data data = IngestTestFixtures.validCommonData();
        assertTrue(ingestValidator.verifyUsage(data, Set.of("anything")));
    }

    @Test
    void verifyPayment_commonModuleSkipsValidation() {
        Data data = IngestTestFixtures.validCommonData();
        assertTrue(ingestValidator.verifyPayment(data, Set.of("cash")));
    }

    @Test
    void stateListMDMS_buildsEmailMap() {
        Map<String, Object> userResponse = Map.of("MdmsRes", Map.of("tenant", Map.of("nationalInfoUser", List.of(
                Map.of("stateCode", "PB", "emailId", "a@b.com", "NodalOfficerName", "Officer")
        ))));
        Map<String, Object> infoResponse = Map.of("MdmsRes", Map.of("tenant", Map.of("nationalInfo", List.of(
                Map.of("stateCode", "PB", "code", "pg.citya")
        ))));
        when(restTemplate.postForObject(anyString(), any(), eq(Map.class)))
                .thenReturn(userResponse)
                .thenReturn(infoResponse);

        Map<String, Map<String, Object>> result = ingestValidator.stateListMDMS(
                IngestTestFixtures.requestInfoWithUuid(IngestTestFixtures.SUPER_UUID, "pg"));
        assertEquals("a@b.com", result.get("PB").get("email"));
        List<String> ulbs = (List<String>) result.get("PB").get("ULBs");
        assertTrue(ulbs.contains("pg.citya"));
    }
}