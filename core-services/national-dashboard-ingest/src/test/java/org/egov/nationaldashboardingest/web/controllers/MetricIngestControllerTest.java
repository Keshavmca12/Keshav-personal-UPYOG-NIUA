package org.egov.nationaldashboardingest.web.controllers;

import org.egov.common.contract.request.RequestInfo;
import org.egov.nationaldashboardingest.web.models.IngestRequest;
import org.egov.nationaldashboardingest.service.IngestService;
import org.egov.nationaldashboardingest.support.IngestTestFixtures;
import org.egov.nationaldashboardingest.web.models.IngestRequest;
import org.egov.nationaldashboardingest.web.models.IngestResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.upyog.externalaudit.service.ExternalApiAuditLogger;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MetricIngestControllerTest {

    @Mock
    private IngestService ingestService;
    @Mock
    private ExternalApiAuditLogger integrationAuditLogger;

    @InjectMocks
    private MetricIngestController controller;

    @Test
    void create_wrapsAuditAndReturnsOk() {
        IngestRequest request = IngestTestFixtures.ingestRequest(
                IngestTestFixtures.validCommonData(),
                RequestInfo.builder().correlationId("corr-1").userInfo(
                        IngestTestFixtures.requestInfoWithUuid(IngestTestFixtures.SUPER_UUID, "pg").getUserInfo()).build());

        when(integrationAuditLogger.logInboundApi(any(), any())).thenAnswer(inv -> {
            var supplier = inv.getArgument(1, java.util.function.Supplier.class);
            return supplier.get();
        });
        when(ingestService.ingestData(request)).thenReturn(List.of(42));

        ResponseEntity<IngestResponse> response = controller.create(request);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(List.of(42), response.getBody().getResponseHash());
    }

    @Test
    void create_resolveTenantFromRequestInfoWhenNoData() {
        IngestRequest request = IngestRequest.builder()
                .requestInfo(RequestInfo.builder().userInfo(
                        org.egov.common.contract.request.User.builder().tenantId("pb.city").build()).build())
                .ingestData(List.of())
                .build();
        when(integrationAuditLogger.logInboundApi(any(), any())).thenAnswer(inv -> inv.getArgument(1, java.util.function.Supplier.class).get());
        when(ingestService.ingestData(request)).thenReturn(List.of(1));
        assertEquals(200, controller.create(request).getStatusCode().value());
    }

    @Test
    void resolveCorrelationId_blankReturnsNull() throws Exception {
        IngestRequest request = IngestTestFixtures.ingestRequest(
                IngestTestFixtures.validCommonData(),
                RequestInfo.builder().correlationId("   ").build());
        var m = MetricIngestController.class.getDeclaredMethod("resolveCorrelationId", IngestRequest.class);
        m.setAccessible(true);
        assertNull(m.invoke(controller, request));
    }

    @Test
    void resolveTenantId_fromRequestInfoUser() throws Exception {
        IngestRequest request = IngestRequest.builder()
                .requestInfo(RequestInfo.builder().userInfo(
                        org.egov.common.contract.request.User.builder().tenantId("tenant-x").build()).build())
                .ingestData(List.of())
                .build();
        var method = MetricIngestController.class.getDeclaredMethod("resolveTenantId", IngestRequest.class);
        method.setAccessible(true);
        assertEquals("tenant-x", method.invoke(controller, request));
    }

    @Test
    void resolveTenantId_fromDataUlb() throws Exception {
        IngestRequest request = IngestTestFixtures.ingestRequest(
                IngestTestFixtures.validCommonData(),
                RequestInfo.builder().build());
        var method = MetricIngestController.class.getDeclaredMethod("resolveTenantId", IngestRequest.class);
        method.setAccessible(true);
        assertEquals("pg.citya", method.invoke(controller, request));
    }
}