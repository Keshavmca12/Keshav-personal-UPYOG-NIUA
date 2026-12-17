package org.egov.wf.repository.querybuilder;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

import org.egov.common.contract.request.RequestInfo;
import org.egov.common.contract.request.User;
import org.egov.wf.config.WorkflowConfig;
import org.egov.wf.web.models.ProcessInstanceSearchCriteria;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class WorkflowQueryBuilderRemainingCoverageTest {

    private WorkflowQueryBuilder queryBuilder;
    private WorkflowConfig config;

    @BeforeEach
    void setUp() {
        config = new WorkflowConfig();
        config.setDefaultLimit(10);
        config.setDefaultOffset(0);
        config.setMaxSearchLimit(50);
        config.setAssignedOnly(false);
        queryBuilder = new WorkflowQueryBuilder(config);
        ReflectionTestUtils.setField(queryBuilder, "isFuzzyEnabled", true);
    }

    @Test
    void coversNearingSlaCountAndStatusesOnSearchAndCount() {
        ProcessInstanceSearchCriteria criteria = baseCriteria();
        criteria.setIsNearingSlaCount(true);
        criteria.setSlotPercentageSlaLimit(100L);
        criteria.setStatus(List.of("APPLIED"));
        criteria.setTenantSpecifiStatus(List.of("pb:APPLIED"));
        criteria.setAssignee("assignee-1");

        List<Object> params = new ArrayList<>();
        assertNotNull(queryBuilder.getProcessInstanceCount(criteria, params, false));
        assertTrue(params.size() > 5);

        params.clear();
        criteria.setHistory(false);
        assertNotNull(queryBuilder.getProcessInstanceIds(criteria, params));
    }

    @Test
    void coversFuzzyBusinessIdBranches() {
        ProcessInstanceSearchCriteria criteria = baseCriteria();
        criteria.setBusinessIds(List.of("BID-1", "BID-2"));
        criteria.setHistory(false);

        ArrayList<Object> params = new ArrayList<>();
        assertNotNull(queryBuilder.getAutoEscalatedApplicationsBusinessIdsQuery(criteria, params));
        assertTrue(String.join(",", params.stream().map(Object::toString).toList()).contains("%"));

        params.clear();
        criteria.setHistory(true);
        params = new ArrayList<>();
        ReflectionTestUtils.setField(queryBuilder, "isFuzzyEnabled", false);
        assertNotNull(queryBuilder.getProcessInstanceIds(criteria, params));
    }

    @Test
    void coversInboxIdQueryStatusBranchesAndNearingSla() throws Exception {
        ProcessInstanceSearchCriteria criteria = baseCriteria();
        criteria.setIsAssignedToMeCount(false);
        criteria.setAssignee("user-1");
        criteria.setTenantSpecifiStatus(List.of("pb:OPEN"));
        criteria.setStatus(List.of("OPEN"));
        criteria.setIsNearingSlaCount(true);
        criteria.setSlotPercentageSlaLimit(50L);

        ArrayList<Object> params = new ArrayList<>();
        assertNotNull(queryBuilder.getInboxIdQuery(criteria, params, true));

        criteria.setModuleName("BPAREG");
        criteria.setTenantSpecifiStatus(new ArrayList<>());
        criteria.setStatusesIrrespectiveOfTenant(List.of("OPEN"));
        params = new ArrayList<>();
        assertNotNull(queryBuilder.getInboxIdQuery(criteria, params, false));
    }

    @Test
    void coversPrivatePaginationWrapperViaReflection() throws Exception {
        ProcessInstanceSearchCriteria criteria = baseCriteria();
        criteria.setLimit(100);
        criteria.setOffset(5);

        Method wrapper = WorkflowQueryBuilder.class.getDeclaredMethod("addPaginationWrapper", String.class,
                List.class, ProcessInstanceSearchCriteria.class);
        wrapper.setAccessible(true);
        List<Object> params = new ArrayList<>();
        String paginated = (String) wrapper.invoke(queryBuilder, "SELECT id FROM t", params, criteria);
        assertNotNull(paginated);
        assertTrue(params.size() >= 2);

        criteria.setLimit(500);
        wrapper.invoke(queryBuilder, "SELECT id FROM t", params, criteria);
    }

    private ProcessInstanceSearchCriteria baseCriteria() {
        ProcessInstanceSearchCriteria criteria = new ProcessInstanceSearchCriteria();
        criteria.setTenantId("pb.amritsar");
        criteria.setHistory(true);
        criteria.setBusinessService("BS");
        criteria.setModuleName("MOD");
        return criteria;
    }

    @Test
    void coversEscalatedApplicationsPaginationBranch() {
        ProcessInstanceSearchCriteria criteria = baseCriteria();
        criteria.setBusinessIds(List.of("esc-1"));
        criteria.setIsEscalatedCount(false);
        criteria.setLimit(5);
        criteria.setOffset(0);

        RequestInfo requestInfo = new RequestInfo();
        User user = new User();
        user.setUuid("emp-1");
        requestInfo.setUserInfo(user);

        ArrayList<Object> params = new ArrayList<>();
        assertNotNull(queryBuilder.getAutoEscalatedApplicationsFinalQuery(requestInfo, criteria, params));
    }
}