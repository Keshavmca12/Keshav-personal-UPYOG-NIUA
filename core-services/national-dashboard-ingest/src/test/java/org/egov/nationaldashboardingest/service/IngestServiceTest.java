package org.egov.nationaldashboardingest.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.egov.nationaldashboardingest.config.ApplicationProperties;
import org.egov.nationaldashboardingest.producer.Producer;
import org.egov.nationaldashboardingest.repository.ElasticSearchRepository;
import org.egov.nationaldashboardingest.support.IngestTestFixtures;
import org.egov.nationaldashboardingest.validators.IngestValidator;
import org.egov.nationaldashboardingest.web.models.IngestAckData;
import org.egov.nationaldashboardingest.web.models.IngestRequest;
import org.egov.nationaldashboardingest.web.models.MasterDataRequest;
import org.egov.tracer.model.CustomException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class IngestServiceTest {

    @Mock
    private CustomIndexRequestDecorator customIndexRequestDecorator;
    @Mock
    private ElasticSearchRepository repository;
    @Mock
    private ApplicationProperties applicationProperties;
    @Mock
    private IngestValidator ingestValidator;
    @Mock
    private AsyncHandler asyncHandler;
    @Mock
    private Producer producer;

    @InjectMocks
    private IngestService ingestService;

    private IngestRequest ingestRequest;
    private final ObjectMapper mapper = new ObjectMapper();

    @BeforeEach
    void setUp() throws Exception {
        ingestRequest = IngestTestFixtures.ingestRequest(
                IngestTestFixtures.validCommonData(),
                IngestTestFixtures.requestInfoWithUuid(IngestTestFixtures.SUPER_UUID, "pg.citya"));
        when(applicationProperties.getNationalDashboardUser()).thenReturn(IngestTestFixtures.nationalDashboardUsers());
        when(applicationProperties.getModuleIndexMapping()).thenReturn(Map.of("COMMON", "common-national-dashboard"));
        when(applicationProperties.getKeyDataTopic()).thenReturn("nss-key");
        when(applicationProperties.getMasterDataIndex()).thenReturn("master-data-index");
        when(ingestValidator.verifyPropertyType(any(), any())).thenReturn(Set.of("x"));
        when(ingestValidator.verifyPaymentChannel(any(), any())).thenReturn(Set.of("cash"));
        when(ingestValidator.verifyIfDataAlreadyIngested(anyList())).thenReturn(IngestAckData.builder().ackEntities(Collections.emptyList()).build());
        when(ingestValidator.verifyUsage(any(), any())).thenReturn(true);
        when(ingestValidator.verifyPayment(any(), any())).thenReturn(true);
        JsonNode node = mapper.readTree("{\"m\":1}");
        when(customIndexRequestDecorator.createFlattenedIndexRequestForCommon(any())).thenReturn(List.of(node));
    }

    @Test
    void ingestData_superUserSuccess() {
        List<Integer> hashes = ingestService.ingestData(ingestRequest);
        assertEquals(1, hashes.size());
        verify(repository).pushDataToKafkaConnector(anyMap());
        verify(producer).push(eq("nss-key"), any());
    }

    @Test
    void ingestData_invalidTenantForNonSuper() {
        when(ingestValidator.verifyTenant(any(), any())).thenReturn(false);
        IngestRequest req = IngestTestFixtures.ingestRequest(
                IngestTestFixtures.validCommonData(),
                IngestTestFixtures.requestInfoWithUuid(IngestTestFixtures.PUNJAB_UUID, "pg.citya"));
        assertThrows(CustomException.class, () -> ingestService.ingestData(req));
    }

    @Test
    void ingestData_invalidUsageThrows() {
        when(ingestValidator.verifyUsage(any(), any())).thenReturn(false);
        assertThrows(CustomException.class, () -> ingestService.ingestData(ingestRequest));
    }

    @Test
    void ingestData_nonCommonModuleUsesStandardDecorator() throws Exception {
        var data = IngestTestFixtures.validCommonData();
        data.setModule("PGR");
        ingestRequest.setIngestData(List.of(data));
        when(applicationProperties.getModuleIndexMapping()).thenReturn(Map.of("PGR", "pgr-national-dashboard"));
        JsonNode node = mapper.readTree("{\"k\":1}");
        when(customIndexRequestDecorator.createFlattenedIndexRequest(any())).thenReturn(List.of(node));

        ingestService.ingestData(ingestRequest);
        verify(customIndexRequestDecorator).createFlattenedIndexRequest(any());
    }

    @Test
    void ingestMasterData_delegatesToRepository() {
        MasterDataRequest masterDataRequest = IngestTestFixtures.masterDataRequest(
                IngestTestFixtures.validMasterData(),
                IngestTestFixtures.requestInfoWithUuid(IngestTestFixtures.SUPER_UUID, "pg.citya"));
        when(customIndexRequestDecorator.createFlattenedMasterDataRequest(any())).thenReturn(List.of("{\"a\":1}"));

        ingestService.ingestMasterData(masterDataRequest);
        verify(ingestValidator).verifyCrossStateMasterDataRequest(masterDataRequest);
        verify(repository).indexFlattenedDataToES(anyMap());
    }
}