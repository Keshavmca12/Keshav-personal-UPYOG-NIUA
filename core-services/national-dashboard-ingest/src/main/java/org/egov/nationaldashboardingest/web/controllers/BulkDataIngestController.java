package org.egov.nationaldashboardingest.web.controllers;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.egov.common.contract.response.ResponseInfo;
import org.egov.nationaldashboardingest.service.BulkIngestService;
import org.egov.nationaldashboardingest.utils.ResponseInfoFactory;
import org.egov.nationaldashboardingest.web.models.BulkIngestInitRequest;
import org.egov.nationaldashboardingest.web.models.BulkIngestInitResponse;
import org.egov.nationaldashboardingest.web.models.BulkIngestStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequestMapping("/bulk/v1")
@RequiredArgsConstructor
public class BulkDataIngestController {

    private final BulkIngestService bulkIngestService;

    @PostMapping("/_init")
    public ResponseEntity<BulkIngestInitResponse> init(@Valid @RequestBody BulkIngestInitRequest ingestInitRequest) {
        log.info("Received bulk ingest init request: {}", ingestInitRequest);

        Integer statusCode = bulkIngestService.init(ingestInitRequest);
        BulkIngestStatus bulkIngestStatus = BulkIngestStatus.fromCode(statusCode);

        ResponseInfo responseInfo = ResponseInfoFactory.createResponseInfoFromRequestInfo(
                ingestInitRequest != null ? ingestInitRequest.getRequestInfo() : null,
                bulkIngestStatus == BulkIngestStatus.SUCCESS
        );

        BulkIngestInitResponse response = BulkIngestInitResponse.builder()
                .responseInfo(responseInfo)
                .status(bulkIngestStatus.getStatus())
                .statusCode(bulkIngestStatus.getCode())
                .message(bulkIngestStatus.getMessage())
                .details(ingestInitRequest != null ? ingestInitRequest.getDetails() : null)
                .build();

        return new ResponseEntity<>(response, bulkIngestStatus.getHttpStatus());
    }
}