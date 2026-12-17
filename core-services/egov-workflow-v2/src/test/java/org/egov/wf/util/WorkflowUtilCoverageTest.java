package org.egov.wf.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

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
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class WorkflowUtilCoverageTest {

    @Mock
    private BusinessServiceRepository businessServiceRepository;

    @Mock
    private WorkflowConfig workflowConfig;

    @InjectMocks
    private WorkflowUtil workflowUtil;

    @BeforeEach
    void setUp() {
        when(workflowConfig.getStateLevelTenantId()).thenReturn("pb");
    }

    @Test
    void getAuditDetails_createAndUpdate() {
        AuditDetails created = workflowUtil.getAuditDetails("user-1", true);
        assertEquals("user-1", created.getCreatedBy());
        assertEquals("user-1", created.getLastModifiedBy());
        assertNotNull(created.getCreatedTime());

        AuditDetails updated = workflowUtil.getAuditDetails("user-2", false);
        assertNull(updated.getCreatedBy());
        assertEquals("user-2", updated.getLastModifiedBy());
    }

    @Test
    void isRoleAvailable_variants() {
        List<Role> roles = new ArrayList<>();
        roles.add(new Role(null, "Employee", "EMPLOYEE", "pb.amritsar"));
        assertFalse(workflowUtil.isRoleAvailable("pb.amritsar", Collections.emptyList(), List.of("EMPLOYEE")));
        assertTrue(workflowUtil.isRoleAvailable("pb.amritsar", roles, List.of("EMPLOYEE")));
        assertTrue(workflowUtil.isRoleAvailable("pb.amritsar", roles, List.of("*")));
        assertTrue(workflowUtil.isRoleAvailable("pb", List.of(Role.builder().code("EMPLOYEE").tenantId("pb").build()),
                List.of("EMPLOYEE")));
        assertFalse(workflowUtil.isRoleAvailable("pb.amritsar", roles, List.of("OTHER")));

        assertFalse(workflowUtil.isRoleAvailable(Collections.emptyList(), List.of("EMPLOYEE")));
        assertTrue(workflowUtil.isRoleAvailable(List.of("EMPLOYEE"), List.of("EMPLOYEE")));
        assertTrue(workflowUtil.isRoleAvailable(List.of("EMPLOYEE"), List.of("*")));
    }

    @Test
    void rolesAllowedInService_andStateMaps() {
        Action action = Action.builder().roles(List.of("R1", "R2")).build();
        State state = new State();
        state.setUuid("state-1");
        state.setTenantId("pb");
        state.setActions(new ArrayList<>(List.of(action)));

        BusinessService service = new BusinessService();
        service.setTenantId("pb");
        service.setStates(new ArrayList<>(List.of(state)));

        assertEquals(List.of("R1", "R2"), workflowUtil.rolesAllowedInService(service));
        assertTrue(workflowUtil.getStateToRoleMap(List.of(service)).containsKey("state-1"));
        assertNotNull(workflowUtil.getTenantIdToBuisnessSevicesMap(List.of(service)).get("pb"));
        assertEquals("pb", workflowUtil.getStateUuidToTenantIdMap(List.of(service)).get("state-1"));
        assertEquals(List.of("R1", "R2"), workflowUtil.getAllRolesFromState(state));
    }

    @Test
    void userRoleMaps() {
        Role role1 = new Role(null, "TL", "TL_CEMP", "pb.amritsar");
        Role role2 = new Role(null, "TL", "TL_CEMP", "pb.jalandhar");
        User user = new User();
        user.setRoles(new ArrayList<>(Arrays.asList(role1, role2)));

        RequestInfo requestInfo = new RequestInfo();
        requestInfo.setUserInfo(user);

        Map<String, List<String>> tenantMap = workflowUtil.getTenantIdToUserRolesMap(requestInfo);
        assertEquals(List.of("TL_CEMP"), tenantMap.get("pb.amritsar"));
        assertEquals(List.of("TL_CEMP"), tenantMap.get("pb.jalandhar"));

        Map<String, List<String>> roleMap = workflowUtil.getRoleToTenantId(requestInfo);
        assertEquals(2, roleMap.get("TL_CEMP").size());
        assertEquals(List.of("pb.amritsar", "pb.jalandhar"), roleMap.get("TL_CEMP"));
    }

    @Test
    void enrichStatusesInSearchCriteria_paths() {
        Map<String, Map<String, List<String>>> roleTenantMapping = new HashMap<>();
        roleTenantMapping.put("TL_CEMP", Map.of(
                "pb.amritsar", List.of("UUID1"),
                "pb", List.of("UUID2")));
        when(businessServiceRepository.getRoleTenantAndStatusMapping()).thenReturn(roleTenantMapping);

        Role tenantRole = new Role(null, "TL", "TL_CEMP", "pb.amritsar");
        RequestInfo requestInfo = new RequestInfo();
        requestInfo.setUserInfo(new User());
        requestInfo.getUserInfo().setRoles(new ArrayList<>(List.of(tenantRole)));

        ProcessInstanceSearchCriteria criteria = new ProcessInstanceSearchCriteria();
        workflowUtil.enrichStatusesInSearchCriteria(requestInfo, criteria);
        assertNotNull(criteria.getTenantSpecifiStatus());
        assertTrue(criteria.getTenantSpecifiStatus().contains("pb.amritsar:UUID1"));

        roleTenantMapping.clear();
        roleTenantMapping.put("PT_CEMP", Map.of("pb", List.of("UUID3")));
        Role stateRole = new Role(null, "PT", "PT_CEMP", "pb");
        requestInfo.getUserInfo().setRoles(new ArrayList<>(List.of(stateRole)));
        criteria = new ProcessInstanceSearchCriteria();
        workflowUtil.enrichStatusesInSearchCriteria(requestInfo, criteria);
        assertEquals(List.of("UUID3"), criteria.getStatus());

        roleTenantMapping.clear();
        roleTenantMapping.put("UNKNOWN", Map.of("pb", List.of("UUID4")));
        requestInfo.getUserInfo().setRoles(new ArrayList<>(List.of(new Role(null, "Other", "OTHER", "pb"))));
        criteria = new ProcessInstanceSearchCriteria();
        workflowUtil.enrichStatusesInSearchCriteria(requestInfo, criteria);
        assertNull(criteria.getTenantSpecifiStatus());
    }

    @Test
    void businessIdsAndLatestProcess() {
        assertTrue(workflowUtil.getBusinessIds(Collections.emptyList()).isEmpty());

        ProcessInstance instance = ProcessInstance.builder().businessId("B1").auditDetails(
                AuditDetails.builder().lastModifiedTime(5L).build()).build();
        ProcessStateAndAction first = new ProcessStateAndAction();
        first.setProcessInstanceFromRequest(instance);

        ProcessInstance newer = ProcessInstance.builder().businessId("B1").auditDetails(
                AuditDetails.builder().lastModifiedTime(10L).build()).build();
        ProcessStateAndAction second = new ProcessStateAndAction();
        second.setProcessInstanceFromRequest(newer);

        assertEquals(1, workflowUtil.getBusinessIds(List.of(first, second)).size());
        assertEquals(second, workflowUtil.getLatestProcessStateAndAction("B1", List.of(first, second)));
    }

    @Test
    void getTenantIds() {
        User user = new User();
        user.setRoles(new ArrayList<>(List.of(
                new Role(null, "R", "R", "pb.amritsar"),
                new Role(null, "R", "R", "pb"))));
        assertEquals(2, workflowUtil.getTenantIds(user).size());
    }
}