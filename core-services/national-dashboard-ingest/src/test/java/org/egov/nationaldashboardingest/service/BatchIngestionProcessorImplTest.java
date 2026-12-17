package org.egov.nationaldashboardingest.service;

import org.egov.common.contract.request.RequestInfo;
import org.egov.nationaldashboardingest.config.ApplicationProperties;
import org.egov.nationaldashboardingest.support.IngestTestFixtures;
import org.egov.nationaldashboardingest.service.impl.BatchIngestionProcessorImpl;
import org.egov.nationaldashboardingest.web.models.Data;
import org.egov.nationaldashboardingest.web.models.IngestRowData;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.ResponseEntity;
import org.upyog.externalaudit.service.ExternalApiAuditLogger;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.mockito.Mockito.reset;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class BatchIngestionProcessorImplTest {

    @Mock
    private IngestService ingestService;
    @Mock
    private ExternalApiAuditLogger integrationAuditLogger;
    @Mock
    private ApplicationProperties applicationProperties;

    private BatchIngestionProcessorImpl processor;

    @BeforeEach
    void stubAudit() {
        processor = new BatchIngestionProcessorImpl(ingestService, integrationAuditLogger, applicationProperties);
        when(integrationAuditLogger.logInboundApi(any(), any())).thenAnswer(inv -> {
            var supplier = inv.getArgument(1, java.util.function.Supplier.class);
            return supplier.get();
        });
        when(ingestService.ingestData(any())).thenReturn(List.of(1));
        when(applicationProperties.getNationalDashboardUser()).thenReturn(IngestTestFixtures.nationalDashboardUsers());
    }

    @Test
    void processBatchWithFallback_emptyBatchNoOp() {
        List<Map<String, Object>> failures = new ArrayList<>();
        processor.processBatchWithFallback(null, null, failures);
        processor.processBatchWithFallback(List.of(), null, failures);
        verifyNoInteractions(ingestService);
    }

    @Test
    void processBatchWithFallback_successRow() {
        Data data = IngestTestFixtures.validCommonData();
        List<Map<String, Object>> failures = new ArrayList<>();
        processor.processBatchWithFallback(
                List.of(IngestRowData.builder().data(data).build()),
                RequestInfo.builder().build(),
                failures);
        verify(ingestService).ingestData(any());
        assertTrue(failures.isEmpty());
    }

    @Test
    void processBatchWithFallback_capturesFailure() {
        reset(integrationAuditLogger);
        when(integrationAuditLogger.logInboundApi(any(), any())).thenThrow(new RuntimeException("fail"));
        Data data = IngestTestFixtures.validCommonData();
        List<Map<String, Object>> failures = new ArrayList<>();
        processor.processBatchWithFallback(
                List.of(IngestRowData.builder().data(data).build()),
                null,
                failures);
        assertEquals(1, failures.size());
    }
}