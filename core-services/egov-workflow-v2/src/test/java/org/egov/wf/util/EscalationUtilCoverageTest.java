package org.egov.wf.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.egov.tracer.model.CustomException;
import org.egov.wf.web.models.Escalation;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class EscalationUtilCoverageTest {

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
}