package org.egov.wf.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.egov.common.contract.request.RequestInfo;
import org.egov.common.contract.request.Role;
import org.egov.common.contract.request.User;
import org.egov.wf.config.WorkflowConfig;
import org.egov.wf.repository.BusinessServiceRepository;
import org.egov.wf.web.models.Action;
import org.egov.wf.web.models.AuditDetails;
import org.egov.wf.web.models.BusinessService;
import org.egov.wf.web.models.ProcessInstance;
import org.egov.wf.web.models.ProcessInstanceSearchCriteria;
import org.egov.wf.web.models.ProcessStateAndAction;
import org.egov.wf.web.models.State;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class WorkflowUtilFullCoverageTest {

    private WorkflowConfig workflowConfig;
    private BusinessServiceRepository repository;
    private WorkflowUtil workflowUtil;

    @BeforeEach
    void setUp() {
        workflowConfig = mock(WorkflowConfig.class);
        repository = mock(BusinessServiceRepository.class);
        workflowUtil = new WorkflowUtil(workflowConfig, repository);
        when(workflowConfig.getStateLevelTenantId()).thenReturn("pb");
    }

    @Test
    void coversAuditDetailsCreateAndUpdate() {
        AuditDetails created = workflowUtil.getAuditDetails("user", true);
        AuditDetails updated = workflowUtil.getAuditDetails("user", false);
        assertEquals("user", created.getCreatedBy());
        assertEquals("user", updated.getLastModifiedBy());
        assertNotNull(created.getCreatedTime());
    }

    @Test
    void coversRoleAvailabilityVariants() {
        List<Role> roles = List.of(Role.builder().code("EMP").tenantId("pb.amritsar").build());
        assertTrue(workflowUtil.isRoleAvailable("pb.amritsar", roles, List.of("EMP")));
        assertTrue(workflowUtil.isRoleAvailable("pb.amritsar", roles, List.of("*")));
        assertFalse(workflowUtil.isRoleAvailable("pb.amritsar", roles, List.of("ADMIN")));
        assertFalse(workflowUtil.isRoleAvailable("pb.amritsar", null, List.of("EMP")));
        assertTrue(workflowUtil.isRoleAvailable(List.of("EMP"), List.of("EMP")));
        assertFalse(workflowUtil.isRoleAvailable(List.of(), List.of("EMP")));
    }

    @Test
    void coversStateToRoleAndTenantMaps() {
        Action action = Action.builder().roles(List.of("EMP")).build();
        State state = State.builder().uuid("s1").tenantId("pb").actions(List.of(action)).build();
        BusinessService service = BusinessService.builder().tenantId("pb").states(List.of(state)).build();
        Map<String, Set<String>> map = workflowUtil.getStateToRoleMap(List.of(service));
        assertEquals(Set.of("EMP"), map.get("s1"));
        assertEquals(1, workflowUtil.getTenantIdToBuisnessSevicesMap(List.of(service)).get("pb").size());
        assertEquals("pb", workflowUtil.getStateUuidToTenantIdMap(List.of(service)).get("s1"));
    }

    @Test
    void coversTenantAndRoleMapsFromRequest() {
        User user = new User();
        user.setRoles(List.of(
                Role.builder().code("EMP").tenantId("pb.amritsar").build(),
                Role.builder().code("EMP").tenantId("pb.jalandhar").build(),
                Role.builder().code("ADMIN").tenantId("pb").build()));
        RequestInfo requestInfo = new RequestInfo();
        requestInfo.setUserInfo(user);
        Map<String, List<String>> tenantToRoles = workflowUtil.getTenantIdToUserRolesMap(requestInfo);
        assertEquals(1, tenantToRoles.get("pb.amritsar").size());
        Map<String, List<String>> roleToTenant = workflowUtil.getRoleToTenantId(requestInfo);
        assertEquals(2, roleToTenant.get("EMP").size());
        assertNotNull(workflowUtil.getTenantIds(user));
    }

    @Test
    void coversEnrichStatusesInSearchCriteria() {
        Map<String, Map<String, List<String>>> mapping = new HashMap<>();
        mapping.put("EMP", Map.of(
                "pb.amritsar", List.of("uuid1"),
                "pb", List.of("uuid2")));
        when(repository.getRoleTenantAndStatusMapping()).thenReturn(mapping);

        User user = new User();
        user.setRoles(List.of(Role.builder().code("EMP").tenantId("pb.amritsar").build()));
        RequestInfo requestInfo = new RequestInfo();
        requestInfo.setUserInfo(user);

        ProcessInstanceSearchCriteria criteria = new ProcessInstanceSearchCriteria();
        workflowUtil.enrichStatusesInSearchCriteria(requestInfo, criteria);
        assertNotNull(criteria.getTenantSpecifiStatus());

        user.setRoles(List.of(Role.builder().code("EMP").tenantId("pb").build()));
        criteria = new ProcessInstanceSearchCriteria();
        workflowUtil.enrichStatusesInSearchCriteria(requestInfo, criteria);
        assertNotNull(criteria.getStatusesIrrespectiveOfTenant());
    }

    @Test
    void coversBusinessIdsAndLatestProcessStateAndAction() {
        ProcessInstance fromRequest = ProcessInstance.builder()
                .businessId("b1")
                .auditDetails(AuditDetails.builder().lastModifiedTime(2L).build())
                .build();
        ProcessStateAndAction first = new ProcessStateAndAction();
        first.setProcessInstanceFromRequest(fromRequest);
        ProcessStateAndAction latest = workflowUtil.getLatestProcessStateAndAction("b1", List.of(first));
        assertEquals(first, latest);
        Set<String> businessIds = workflowUtil.getBusinessIds(List.of(first));
        assertEquals(Set.of("b1"), businessIds);
        assertTrue(workflowUtil.getBusinessIds(new ArrayList<>()).isEmpty());
    }

    @Test
    void coversRolesFromState() {
        State state = State.builder().actions(List.of(Action.builder().roles(List.of("EMP")).build())).build();
        assertEquals(List.of("EMP"), workflowUtil.getAllRolesFromState(state));
        assertTrue(workflowUtil.getAllRolesFromState(State.builder().build()).isEmpty());
        assertTrue(workflowUtil.rolesAllowedInService(BusinessService.builder().states(List.of(state)).build()).contains("EMP"));
    }

    @Test
    void coversRemainingBranches() {
        assertFalse(workflowUtil.isRoleAvailable(List.of("OTHER"), List.of("EMP")));
        User user = new User();
        user.setRoles(List.of(
                Role.builder().code("R1").tenantId("pb.amritsar").build(),
                Role.builder().code("R2").tenantId("pb.amritsar").build()));
        RequestInfo requestInfo = new RequestInfo();
        requestInfo.setUserInfo(user);
        assertEquals(2, workflowUtil.getTenantIdToUserRolesMap(requestInfo).get("pb.amritsar").size());

        BusinessService first = BusinessService.builder().tenantId("pb").businessService("A").states(List.of()).build();
        BusinessService second = BusinessService.builder().tenantId("pb").businessService("B").states(List.of()).build();
        assertEquals(2, workflowUtil.getTenantIdToBuisnessSevicesMap(List.of(first, second)).get("pb").size());
        assertFalse(workflowUtil.isRoleAvailable("pb", List.of(Role.builder().code("EMP").tenantId(null).build()),
                List.of("EMP")));
    }
}