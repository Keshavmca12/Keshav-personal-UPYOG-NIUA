package org.egov.wf.web.models;

import org.egov.wf.testsupport.ModelCoverageHelper;
import org.egov.wf.web.models.user.UserDetailResponse;
import org.egov.wf.web.models.user.UserSearchRequest;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import org.junit.jupiter.api.Test;

class WebModelsCoverageTest {

    @Test
    void coverAction() throws Exception {
        assertDoesNotThrow(() -> ModelCoverageHelper.coverDataClass(Action.class));
    }

    @Test
    void coverAuditDetails() throws Exception {
        assertDoesNotThrow(() -> ModelCoverageHelper.coverBuilder(AuditDetails.class));
    }

    @Test
    void coverBusinessService() throws Exception {
        assertDoesNotThrow(() -> ModelCoverageHelper.coverDataClass(BusinessService.class));
    }

    @Test
    void coverBusinessServiceRequest() throws Exception {
        assertDoesNotThrow(() -> ModelCoverageHelper.coverDataClass(BusinessServiceRequest.class));
    }

    @Test
    void coverBusinessServiceResponse() throws Exception {
        assertDoesNotThrow(() -> ModelCoverageHelper.coverBuilder(BusinessServiceResponse.class));
    }

    @Test
    void coverBusinessServiceSearchCriteria() throws Exception {
        assertDoesNotThrow(() -> ModelCoverageHelper.coverDataClass(BusinessServiceSearchCriteria.class));
    }

    @Test
    void coverDocument() throws Exception {
        assertDoesNotThrow(() -> ModelCoverageHelper.coverDataClass(Document.class));
    }

    @Test
    void coverError() throws Exception {
        assertDoesNotThrow(() -> ModelCoverageHelper.coverBuilder(Error.class));
    }

    @Test
    void coverErrorRes() throws Exception {
        assertDoesNotThrow(() -> ModelCoverageHelper.coverBuilder(ErrorRes.class));
    }

    @Test
    void coverEscalation() throws Exception {
        assertDoesNotThrow(() -> ModelCoverageHelper.coverBuilder(Escalation.class));
    }

    @Test
    void coverEscalationResponse() throws Exception {
        assertDoesNotThrow(() -> ModelCoverageHelper.coverDataClass(EscalationResponse.class));
    }

    @Test
    void coverEscalationSearchCriteria() throws Exception {
        assertDoesNotThrow(() -> ModelCoverageHelper.coverDataClass(EscalationSearchCriteria.class));
    }

    @Test
    void coverProcessInstance() throws Exception {
        assertDoesNotThrow(() -> ModelCoverageHelper.coverBuilder(ProcessInstance.class));
    }

    @Test
    void coverProcessInstanceRequest() throws Exception {
        assertDoesNotThrow(() -> ModelCoverageHelper.coverBuilder(ProcessInstanceRequest.class));
    }

    @Test
    void coverProcessInstanceResponse() throws Exception {
        assertDoesNotThrow(() -> ModelCoverageHelper.coverBuilder(ProcessInstanceResponse.class));
    }

    @Test
    void coverProcessInstanceSearchCriteria() throws Exception {
        assertDoesNotThrow(() -> ModelCoverageHelper.coverDataClass(ProcessInstanceSearchCriteria.class));
    }

    @Test
    void coverProcessStateAndAction() throws Exception {
        assertDoesNotThrow(() -> ModelCoverageHelper.coverDataClass(ProcessStateAndAction.class));
    }

    @Test
    void coverRequestInfoWrapper() throws Exception {
        assertDoesNotThrow(() -> ModelCoverageHelper.coverBuilder(RequestInfoWrapper.class));
    }

    @Test
    void coverState() throws Exception {
        assertDoesNotThrow(() -> ModelCoverageHelper.coverDataClass(State.class));
    }

    @Test
    void coverStatusCountRequest() throws Exception {
        assertDoesNotThrow(() -> ModelCoverageHelper.coverDataClass(StatusCountRequest.class));
    }

    @Test
    void coverUserDetailResponse() throws Exception {
        assertDoesNotThrow(() -> ModelCoverageHelper.coverBuilder(UserDetailResponse.class));
    }

    @Test
    void coverUserSearchRequest() throws Exception {
        assertDoesNotThrow(() -> ModelCoverageHelper.coverDataClass(UserSearchRequest.class));
    }
}