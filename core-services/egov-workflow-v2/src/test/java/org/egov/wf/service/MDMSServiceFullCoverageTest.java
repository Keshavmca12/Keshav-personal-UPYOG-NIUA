package org.egov.wf.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.egov.common.contract.request.RequestInfo;
import org.egov.wf.config.WorkflowConfig;
import org.egov.wf.repository.ServiceRequestRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class MDMSServiceFullCoverageTest {

    private WorkflowConfig config;
    private ServiceRequestRepository repository;
    private MDMSService mdmsService;

    @BeforeEach
    void setUp() {
        config = new WorkflowConfig();
        config.setMdmsHost("http://mdms");
        config.setMdmsEndPoint("/egov-mdms-service/v1/_search");
        config.setStateLevelTenantId("pb");
        WorkflowConfig workflowConfig = new WorkflowConfig();
        workflowConfig.setStateLevelTenantId("pb");
        repository = mock(ServiceRequestRepository.class);
        mdmsService = new MDMSService(config, repository, workflowConfig);
    }

    @Test
    void stateLevelMappingLoadsFromMdms() {
        when(repository.fetchResult(any(), any())).thenReturn(stateLevelMdmsPayload());
        mdmsService.stateLevelMapping();
        Map<String, Boolean> mapping = mdmsService.getStateLevelMapping();
        assertEquals(Boolean.TRUE, mapping.get("BPAREG"));
    }

    @Test
    void fetchSlotPercentageForNearingSlaReadsPath() {
        when(repository.fetchResult(any(), any())).thenReturn(slotPercentagePayload());
        Integer slot = mdmsService.fetchSlotPercentageForNearingSla(new RequestInfo());
        assertEquals(75, slot);
    }

    private static Map<String, Object> stateLevelMdmsPayload() {
        Map<String, Object> entry = new HashMap<>();
        entry.put("businessService", "BPAREG");
        entry.put("isStatelevel", "true");
        Map<String, Object> workflow = Map.of("BusinessServiceMasterConfig", List.of(entry));
        Map<String, Object> mdmsRes = Map.of("Workflow", workflow);
        return Map.of("MdmsRes", mdmsRes);
    }

    private static Map<String, Object> slotPercentagePayload() {
        Map<String, Object> wfSla = Map.of("slotPercentage", 75);
        Map<String, Object> commonMasters = Map.of("wfSlaConfig", List.of(wfSla));
        Map<String, Object> mdmsRes = Map.of("common-masters", commonMasters);
        return Map.of("MdmsRes", mdmsRes);
    }
}