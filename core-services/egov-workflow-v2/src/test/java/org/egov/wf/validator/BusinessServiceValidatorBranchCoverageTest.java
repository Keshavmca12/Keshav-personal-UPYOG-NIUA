package org.egov.wf.validator;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;

import org.egov.tracer.model.CustomException;
import org.egov.wf.repository.BusinessServiceRepository;
import org.egov.wf.web.models.Action;
import org.egov.wf.web.models.BusinessService;
import org.egov.wf.web.models.BusinessServiceRequest;
import org.egov.wf.web.models.State;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class BusinessServiceValidatorBranchCoverageTest {

    @Mock
    private BusinessServiceRepository repository;

    private BusinessServiceValidator validator;

    @BeforeEach
    void setUp() {
        validator = new BusinessServiceValidator(repository);
    }

    @Test
    void validateCreateDetectsDuplicateBusinessServiceStateAndAction() {
        Action action = Action.builder().uuid("a1").action("FORWARD").roles(List.of("EMP"))
                .currentState("s1").nextState("s2").build();
        State state = State.builder().uuid("st1").state("OPEN").actions(new ArrayList<>(List.of(action, action))).build();
        BusinessService service = BusinessService.builder().uuid("bs1").businessService("BS").tenantId("pb")
                .states(new ArrayList<>(List.of(state, state))).build();
        BusinessServiceRequest request = new BusinessServiceRequest();
        request.setBusinessServices(new ArrayList<>(List.of(service, service)));

        assertThrows(CustomException.class, () -> validator.validateCreateRequest(request));
    }

    @Test
    void validateUpdateWhenDbSizeMismatch() {
        BusinessService fromDb = BusinessService.builder().uuid("bs1").businessService("BS").tenantId("pb")
                .states(new ArrayList<>()).build();
        when(repository.getBusinessServices(any())).thenReturn(List.of(fromDb));

        BusinessService fromRequest = BusinessService.builder().uuid("bs1").businessService("BS").tenantId("pb")
                .states(new ArrayList<>(List.of(State.builder().uuid("st1").state("OPEN").actions(new ArrayList<>()).build())))
                .build();
        BusinessServiceRequest request = new BusinessServiceRequest();
        request.setBusinessServices(new ArrayList<>(List.of(fromRequest, fromRequest)));

        assertThrows(CustomException.class, () -> validator.validateUpdate(request));
    }

    @Test
    void validateUpdateWhenUuidMissingInDb() {
        BusinessService fromDb = BusinessService.builder().uuid("bs1").businessService("BS").tenantId("pb")
                .states(new ArrayList<>(List.of(State.builder().uuid("st-db").state("OPEN").actions(new ArrayList<>()).build())))
                .build();
        when(repository.getBusinessServices(any())).thenReturn(List.of(fromDb));

        BusinessService fromRequest = BusinessService.builder().uuid("bs1").businessService("BS").tenantId("pb")
                .states(new ArrayList<>(List.of(
                        State.builder().uuid("st-missing").state("OPEN")
                                .actions(new ArrayList<>(List.of(Action.builder().uuid("ac1").action("A")
                                        .currentState("s1").nextState("s2").roles(List.of("R")).build())))
                                .build())))
                .build();
        BusinessServiceRequest request = new BusinessServiceRequest();
        request.setBusinessServices(new ArrayList<>(List.of(fromRequest)));

        assertThrows(CustomException.class, () -> validator.validateUpdate(request));
    }
}