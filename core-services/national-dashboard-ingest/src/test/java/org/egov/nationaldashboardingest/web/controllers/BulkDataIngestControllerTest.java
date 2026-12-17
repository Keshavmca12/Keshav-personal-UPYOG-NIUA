package org.egov.nationaldashboardingest.web.controllers;

import org.egov.common.contract.request.RequestInfo;
import org.egov.nationaldashboardingest.service.BulkIngestService;
import org.egov.nationaldashboardingest.web.models.BulkIngestInitDetail;
import org.egov.nationaldashboardingest.web.models.BulkIngestInitRequest;
import org.egov.nationaldashboardingest.web.models.BulkIngestInitResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BulkDataIngestControllerTest {

    @Mock
    private BulkIngestService bulkIngestService;

    @InjectMocks
    private BulkDataIngestController bulkDataIngestController;

    private BulkIngestInitRequest request;
    private BulkIngestInitDetail details;

    @BeforeEach
    void setUp() {
        details = new BulkIngestInitDetail("test.xlsx", "pb");
        request = BulkIngestInitRequest.builder()
                .details(details)
                .requestInfo(new RequestInfo())
                .build();
    }

    @Test
    void testInit_Success() {
        when(bulkIngestService.init(request)).thenReturn(1);

        ResponseEntity<BulkIngestInitResponse> responseEntity = bulkDataIngestController.init(request);

        assertEquals(HttpStatus.OK, responseEntity.getStatusCode());
        assertNotNull(responseEntity.getBody());
        assertEquals("SUCCESS", responseEntity.getBody().getStatus());
        assertEquals(1, responseEntity.getBody().getStatusCode());
        assertEquals("Bulk ingest init request pushed to queue successfully", responseEntity.getBody().getMessage());
        assertEquals(details, responseEntity.getBody().getDetails());
    }

    @Test
    void testInit_AlreadyPresent() {
        when(bulkIngestService.init(request)).thenReturn(2);

        ResponseEntity<BulkIngestInitResponse> responseEntity = bulkDataIngestController.init(request);

        assertEquals(HttpStatus.OK, responseEntity.getStatusCode());
        assertEquals("ALREADY_PRESENT", responseEntity.getBody().getStatus());
    }

    @Test
    void testInit_Failed() {
        when(bulkIngestService.init(request)).thenReturn(3);

        ResponseEntity<BulkIngestInitResponse> responseEntity = bulkDataIngestController.init(request);

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, responseEntity.getStatusCode());
        assertEquals("FAILED", responseEntity.getBody().getStatus());
    }
}