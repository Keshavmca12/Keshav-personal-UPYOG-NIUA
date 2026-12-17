package org.egov.wf.validator;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.egov.common.contract.request.RequestInfo;
import org.egov.common.contract.request.Role;
import org.egov.common.contract.request.User;
import org.egov.tracer.model.CustomException;
import org.egov.wf.util.BusinessUtil;
import org.egov.wf.util.WorkflowUtil;
import org.egov.wf.web.models.Action;
import org.egov.wf.web.models.BusinessService;
import org.egov.wf.web.models.Document;
import org.egov.wf.web.models.ProcessInstance;
import org.egov.wf.web.models.ProcessStateAndAction;
import org.egov.wf.web.models.State;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class WorkflowValidatorFullCoverageTest {

  @Mock
  private WorkflowUtil workflowUtil;
  @Mock
  private BusinessUtil businessUtil;

  private WorkflowValidator validator;

  @BeforeEach
  void setUp() {
    validator = new WorkflowValidator(workflowUtil, businessUtil);
  }

  @Test
  void validateRequestHappyPath() {
    when(businessUtil.getBusinessService(anyString(), anyString())).thenReturn(businessService());
    when(workflowUtil.getTenantIdToUserRolesMap(any())).thenReturn(Map.of("pb.amritsar", List.of("EMP")));
    when(workflowUtil.isRoleAvailable(anyList(), anyList())).thenReturn(true);
    when(workflowUtil.rolesAllowedInService(any())).thenReturn(List.of("EMP"));

    RequestInfo requestInfo = requestInfo("EMPLOYEE", "uuid-1");
    ProcessStateAndAction psa = processStateAndAction(false, false, true);

    assertDoesNotThrow(() -> validator.validateRequest(requestInfo, List.of(psa)));
  }

  @Test
  void validateDocumentsWhenRequired() {
    when(businessUtil.getBusinessService(anyString(), anyString())).thenReturn(businessService());
    when(workflowUtil.getTenantIdToUserRolesMap(any())).thenReturn(Map.of("pb.amritsar", List.of("EMP")));
    when(workflowUtil.isRoleAvailable(anyList(), anyList())).thenReturn(true);
    when(workflowUtil.rolesAllowedInService(any())).thenReturn(List.of("EMP"));

    ProcessStateAndAction psa = processStateAndAction(false, true, true);
    psa.getResultantState().setDocUploadRequired(true);
    psa.getProcessInstanceFromRequest().setDocuments(new ArrayList<>());
    assertThrows(CustomException.class,
        () -> validator.validateRequest(requestInfo("EMPLOYEE", "uuid-1"), List.of(psa)));
  }

  @Test
  void validateRatingRequiresRateAction() {
    when(businessUtil.getBusinessService(anyString(), anyString())).thenReturn(businessService());
    when(workflowUtil.getTenantIdToUserRolesMap(any())).thenReturn(Map.of("pb.amritsar", List.of("EMP")));
    when(workflowUtil.isRoleAvailable(anyList(), anyList())).thenReturn(true);

    ProcessStateAndAction psa = processStateAndAction(false, false, true);
    psa.getProcessInstanceFromRequest().setRating(5);
    psa.getAction().setAction("FORWARD");
    assertThrows(CustomException.class,
        () -> validator.validateRequest(requestInfo("EMPLOYEE", "uuid-1"), List.of(psa)));
  }

  @Test
  void validateCitizenAssigneePaths() {
    when(businessUtil.getBusinessService(anyString(), anyString())).thenReturn(businessService());
    when(workflowUtil.getTenantIdToUserRolesMap(any())).thenReturn(Map.of("pb.amritsar", List.of("EMP")));
    when(workflowUtil.isRoleAvailable(anyList(), anyList())).thenReturn(true);
    when(workflowUtil.rolesAllowedInService(any())).thenReturn(List.of("EMP"));

    RequestInfo citizen = requestInfo("CITIZEN", "citizen-1");
    ProcessStateAndAction psa = processStateAndAction(false, false, true);
    User assignee = new User();
    assignee.setUuid("other");
    assignee.setType("CITIZEN");
    psa.getProcessInstanceFromDb().setAssignes(List.of(assignee));
    assertThrows(CustomException.class, () -> validator.validateRequest(citizen, List.of(psa)));
  }

  @Test
  void validateMergesStateLevelRoles() {
    Map<String, List<String>> roleMap = new HashMap<>();
    roleMap.put("pb.amritsar", List.of("EMP"));
    roleMap.put("pb", List.of("STATE_EMP"));
    when(businessUtil.getBusinessService(anyString(), anyString())).thenReturn(businessService());
    when(workflowUtil.getTenantIdToUserRolesMap(any())).thenReturn(roleMap);
    when(workflowUtil.isRoleAvailable(anyList(), anyList())).thenReturn(true);
    when(workflowUtil.rolesAllowedInService(any())).thenReturn(List.of("EMP"));

    ProcessStateAndAction psa = processStateAndAction(false, true, false);
    assertDoesNotThrow(() -> validator.validateRequest(requestInfo("EMPLOYEE", "uuid-1"), List.of(psa)));
  }

  @Test
  void validateNullActionOnNonTerminateStateThrows() {
    when(businessUtil.getBusinessService(anyString(), anyString())).thenReturn(businessService());
    when(workflowUtil.getTenantIdToUserRolesMap(any())).thenReturn(Map.of("pb.amritsar", List.of("EMP")));

    ProcessStateAndAction psa = processStateAndAction(false, true, false);
    psa.setAction(null);
    assertThrows(CustomException.class,
        () -> validator.validateRequest(requestInfo("EMPLOYEE", "uuid-1"), List.of(psa)));
  }

  @Test
  void validateInvalidAssigneeForTransition() {
    when(businessUtil.getBusinessService(anyString(), anyString())).thenReturn(businessService());
    when(workflowUtil.getTenantIdToUserRolesMap(any())).thenReturn(Map.of("pb.amritsar", List.of("EMP")));
    when(workflowUtil.isRoleAvailable(anyList(), anyList())).thenReturn(true);
    when(workflowUtil.isRoleAvailable(anyString(), anyList(), anyList())).thenReturn(false);

    ProcessStateAndAction psa = processStateAndAction(false, true, true);
    User assignee = new User();
    assignee.setUuid("bad-assignee");
    assignee.setRoles(List.of(Role.builder().code("NONE").tenantId("pb.amritsar").build()));
    psa.getProcessInstanceFromRequest().setAssignes(List.of(assignee));
    assertThrows(CustomException.class,
        () -> validator.validateRequest(requestInfo("EMPLOYEE", "uuid-1"), List.of(psa)));
  }

  @Test
  void validateCitizenSendBackAuthorization() {
    when(businessUtil.getBusinessService(anyString(), anyString())).thenReturn(businessService());
    when(workflowUtil.getTenantIdToUserRolesMap(any())).thenReturn(Map.of("pb.amritsar", List.of("EMP")));
    when(workflowUtil.isRoleAvailable(anyList(), anyList())).thenReturn(true);
    when(workflowUtil.rolesAllowedInService(any())).thenReturn(List.of("EMP"));

    RequestInfo citizen = requestInfo("CITIZEN", "citizen-1");
    ProcessStateAndAction psa = processStateAndAction(false, false, true);
    psa.getProcessInstanceFromDb().setAction("SENDBACKTOCITIZEN");
    User assignee = new User();
    assignee.setUuid("someone-else");
    psa.getProcessInstanceFromDb().setAssignes(List.of(assignee));
    assertThrows(CustomException.class, () -> validator.validateRequest(citizen, List.of(psa)));
  }

  @Test
  void validateNonTransitionRequiresServiceRole() {
    when(businessUtil.getBusinessService(anyString(), anyString())).thenReturn(businessService());
    when(workflowUtil.getTenantIdToUserRolesMap(any())).thenReturn(Map.of("pb.amritsar", List.of("EMP")));
    when(workflowUtil.isRoleAvailable(anyList(), anyList())).thenReturn(true, false);
    when(workflowUtil.rolesAllowedInService(any())).thenReturn(List.of("ADMIN"));

    ProcessStateAndAction psa = processStateAndAction(false, false, true);
    assertThrows(CustomException.class,
        () -> validator.validateRequest(requestInfo("EMPLOYEE", "uuid-1"), List.of(psa)));
  }

  private RequestInfo requestInfo(String type, String uuid) {
    User user = new User();
    user.setUuid(uuid);
    user.setType(type);
    user.setRoles(List.of(Role.builder().code("EMP").tenantId("pb.amritsar").build()));
    RequestInfo requestInfo = new RequestInfo();
    requestInfo.setUserInfo(user);
    return requestInfo;
  }

  private BusinessService businessService() {
    State state = State.builder().uuid("s1").actions(List.of(Action.builder()
        .roles(List.of("EMP")).currentState("s1").nextState("s2").action("FORWARD").build())).build();
    return BusinessService.builder().businessService("BS").tenantId("pb.amritsar").states(List.of(state)).build();
  }

  private ProcessStateAndAction processStateAndAction(boolean terminate, boolean stateChanging, boolean withDb) {
    State current = State.builder().uuid("s1").isTerminateState(terminate).businessServiceId("bs").actions(List.of(
        Action.builder().roles(List.of("EMP")).currentState("s1").nextState(stateChanging ? "s2" : "s1")
            .action("FORWARD").build())).build();
    State resultant = State.builder().uuid("s2").state("APPROVED").docUploadRequired(false)
        .actions(List.of(Action.builder().roles(List.of("EMP")).currentState("s2").nextState("s3").action("APPROVE").build()))
        .build();
    Action action = Action.builder().roles(List.of("EMP")).currentState("s1").nextState(stateChanging ? "s2" : "s1")
        .action("FORWARD").build();
    ProcessInstance fromRequest = ProcessInstance.builder().tenantId("pb.amritsar").businessService("BS")
        .assignes(new ArrayList<>()).documents(List.of(new Document())).build();
    ProcessInstance fromDb = withDb ? ProcessInstance.builder().tenantId("pb.amritsar").businessService("BS")
        .action("FORWARD").assignes(new ArrayList<>()).build() : null;
    ProcessStateAndAction psa = new ProcessStateAndAction();
    psa.setCurrentState(current);
    psa.setResultantState(resultant);
    psa.setAction(action);
    psa.setProcessInstanceFromRequest(fromRequest);
    psa.setProcessInstanceFromDb(fromDb);
    return psa;
  }
}