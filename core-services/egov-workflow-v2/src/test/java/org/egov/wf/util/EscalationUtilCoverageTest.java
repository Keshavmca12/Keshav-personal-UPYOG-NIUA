package org.egov.wf.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.egov.tracer.model.CustomException;
import org.egov.wf.service.BusinessMasterService;
import org.egov.wf.web.models.BusinessService;
import org.egov.wf.web.models.Escalation;
import org.egov.wf.web.models.State;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EscalationUtilCoverageTest {

    @Mock
    private BusinessMasterService businessMasterService;

    @InjectMocks
    private EscalationUtil escalationUtil;

    @Test
    void getEscalationsFromConfig_filtersAndBuilds() {
        Map<String, Object> entry = new LinkedHashMap<>();
        entry.put("businessService", "TL");
        entry.put("state", "PENDING");
        entry.put("action", "ESCALATE");
        entry.put("module", "TL");
        entry.put("topic", "topic");
        entry.put("stateSLA", 1.0d);
        entry.put("businessSLA", 2.0d);

        Map<String, Object> ignored = new LinkedHashMap<>();
        ignored.put("businessService", "OTHER");

        Map<String, Object> mdms = Map.of("MdmsRes", Map.of("Workflow", Map.of("AutoEscalation", List.of(entry, ignored))));

        List<Escalation> escalations = escalationUtil.getEscalationsFromConfig("TL", mdms);
        assertEquals(1, escalations.size());
        assertEquals("ESCALATE", escalations.get(0).getAction());
    }

    @Test
    void getEscalationsFromConfig_invalidConfig() {
        Map<String, Object> entry = new HashMap<>();
        entry.put("businessService", "TL");
        entry.put("state", "PENDING");
        entry.put("action", "ESCALATE");
        entry.put("module", "TL");
        entry.put("topic", "topic");
        Map<String, Object> mdms = Map.of("MdmsRes", Map.of("Workflow", Map.of("AutoEscalation", List.of(entry))));
        assertThrows(CustomException.class, () -> escalationUtil.getEscalationsFromConfig("TL", mdms));
    }

    @Test
    void getTenantIds_readsJsonPath() {
        Map<String, Object> mdms = Map.of("MdmsRes", Map.of("tenant", Map.of("tenants", List.of(Map.of("code", "pb")))));
        List<String> tenantIds = escalationUtil.getTenantIds(mdms);
        assertEquals(1, tenantIds.size());
    }

    @Test
    void getStatusUUIDWhenServiceNullInListThrows() {
        when(businessMasterService.search(any())).thenReturn(new java.util.ArrayList<>(java.util.Collections.singletonList(null)));
        assertThrows(CustomException.class, () -> escalationUtil.getStatusUUID("OPEN", "pb", "BS"));
    }

    @Test
    void getStatusUUIDWhenStateMissingThrows() {
        BusinessService service = BusinessService.builder().businessService("BS").states(List.of()).build();
        when(businessMasterService.search(any())).thenReturn(List.of(service));
        assertThrows(CustomException.class, () -> escalationUtil.getStatusUUID("OPEN", "pb", "BS"));
    }

    @Test
    void getStatusUUIDReturnsMatchingState() {
        State state = State.builder().state("OPEN").uuid("uuid-open").build();
        BusinessService service = BusinessService.builder().businessService("BS").states(List.of(state)).build();
        when(businessMasterService.search(any())).thenReturn(List.of(service));
        assertEquals("uuid-open", escalationUtil.getStatusUUID("open", "pb", "BS"));
    }

    @Test
    void daysToMillisecondHandlesEdgeTypes() {
        assertEquals(86_400_000L, escalationUtil.daysToMillisecond(1.0d));
        org.junit.jupiter.api.Assertions.assertNull(escalationUtil.daysToMillisecond((Object) null));
        org.junit.jupiter.api.Assertions.assertNull(escalationUtil.daysToMillisecond("not-a-number"));
    }
}