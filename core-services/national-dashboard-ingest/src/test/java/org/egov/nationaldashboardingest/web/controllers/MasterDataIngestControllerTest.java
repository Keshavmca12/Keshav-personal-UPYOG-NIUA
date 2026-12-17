package org.egov.nationaldashboardingest.web.controllers;

import org.egov.nationaldashboardingest.service.IngestService;
import org.egov.nationaldashboardingest.support.IngestTestFixtures;
import org.egov.nationaldashboardingest.web.models.MasterDataRequest;
import org.egov.nationaldashboardingest.web.models.MasterDataResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MasterDataIngestControllerTest {

    @Mock
    private IngestService ingestService;

    @InjectMocks
    private MasterDataIngestController controller;

    @Test
    void create_returnsOk() {
        MasterDataRequest request = IngestTestFixtures.masterDataRequest(
                IngestTestFixtures.validMasterData(),
                IngestTestFixtures.requestInfoWithUuid(IngestTestFixtures.SUPER_UUID, "pg"));
        ResponseEntity<MasterDataResponse> response = controller.create(request);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody().getResponseInfo());
        verify(ingestService).ingestMasterData(request);
    }
}