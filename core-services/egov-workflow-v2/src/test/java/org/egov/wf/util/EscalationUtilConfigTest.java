package org.egov.wf.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.egov.tracer.model.CustomException;
import org.egov.wf.service.BusinessMasterService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class EscalationUtilConfigTest {

  @Mock private BusinessMasterService businessMasterService;
  @InjectMocks private EscalationUtil escalationUtil;

  @Test
  void getEscalationsFromConfigParsesMdms() {
    Map<String, Object> entry = new HashMap<>();
    entry.put("businessService", "TL");
    entry.put("state", "PENDING");
    entry.put("action", "ESCALATE");
    entry.put("module", "TL");
    entry.put("topic", "t");
    entry.put("stateSLA", 1.0);
    entry.put("businessSLA", 2.0);
    Map<String, Object> mdms = Map.of(
        "MdmsRes",
        Map.of(
            "Workflow", Map.of("AutoEscalation", List.of(entry)),
            "tenant", Map.of("tenants", List.of(Map.of("code", "pb")))));
    assertEquals(1, escalationUtil.getEscalationsFromConfig("TL", mdms).size());
    assertEquals(1, escalationUtil.getTenantIds(mdms).size());
  }

  @Test
  void getEscalationsFromConfigRejectsInvalidSla() {
    Map<String, Object> entry = new HashMap<>();
    entry.put("businessService", "TL");
    entry.put("state", "PENDING");
    entry.put("action", "ESCALATE");
    entry.put("module", "TL");
    entry.put("topic", "t");
    Map<String, Object> mdms = Map.of("MdmsRes", Map.of("Workflow", Map.of("AutoEscalation", List.of(entry))));
    assertThrows(CustomException.class, () -> escalationUtil.getEscalationsFromConfig("TL", mdms));
  }
}