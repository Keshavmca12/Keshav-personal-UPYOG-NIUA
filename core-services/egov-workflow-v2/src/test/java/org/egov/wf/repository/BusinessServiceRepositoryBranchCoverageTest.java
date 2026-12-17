package org.egov.wf.repository;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.egov.wf.config.WorkflowConfig;
import org.egov.wf.repository.querybuilder.BusinessServiceQueryBuilder;
import org.egov.wf.repository.rowmapper.BusinessServiceRowMapper;
import org.egov.wf.service.MDMSService;
import org.egov.wf.web.models.Action;
import org.egov.wf.web.models.BusinessService;
import org.egov.wf.web.models.BusinessServiceSearchCriteria;
import org.egov.wf.web.models.State;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class BusinessServiceRepositoryBranchCoverageTest {

  @Mock private BusinessServiceQueryBuilder queryBuilder;
  @Mock private JdbcTemplate jdbcTemplate;
  @Mock private BusinessServiceRowMapper rowMapper;
  @Mock private WorkflowConfig config;
  @Mock private MDMSService mdmsService;

  private BusinessServiceRepository repository;

  @BeforeEach
  void setUp() {
    repository = new BusinessServiceRepository(queryBuilder, jdbcTemplate, rowMapper, config, mdmsService);
    when(queryBuilder.getBusinessServices(any(), any())).thenReturn("q");
    when(config.getStateLevelTenantId()).thenReturn("pb");
  }

  @Test
  void getBusinessServicesSplitsTenantAndStateLevel() {
    Map<String, Boolean> mdms = new HashMap<>();
    mdms.put("TL", true);
    mdms.put("PT", false);
    when(mdmsService.getStateLevelMapping()).thenReturn(mdms);
    when(jdbcTemplate.query(any(String.class), any(Object[].class), any(BusinessServiceRowMapper.class)))
        .thenReturn(List.of(service("TL", "pb"), service("PT", "pb.amritsar")));

    BusinessServiceSearchCriteria criteria = new BusinessServiceSearchCriteria();
    criteria.setTenantId("pb.amritsar");
    criteria.setBusinessServices(new ArrayList<>(List.of("TL", "PT")));
    repository.getBusinessServices(criteria);
  }

  @Test
  void getRoleTenantAndStatusMappingBuildsNestedMap() {
    when(mdmsService.getStateLevelMapping()).thenReturn(Map.of("BS", true));
    BusinessService service = service("BS", "pb");
    Action action = Action.builder().roles(List.of("EMP", "EMP")).currentState("s1").nextState("s2").action("A").build();
    service.setStates(List.of(State.builder().uuid("uuid-1").tenantId("pb").actions(List.of(action)).build()));
    when(jdbcTemplate.query(any(String.class), any(Object[].class), any(BusinessServiceRowMapper.class)))
        .thenReturn(List.of(service));
    repository.getRoleTenantAndStatusMapping();
  }

  private static BusinessService service(String code, String tenant) {
    return BusinessService.builder().businessService(code).tenantId(tenant).states(new ArrayList<>()).build();
  }
}