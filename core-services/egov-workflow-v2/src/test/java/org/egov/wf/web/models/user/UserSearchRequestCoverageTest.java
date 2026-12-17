package org.egov.wf.web.models.user;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.egov.common.contract.request.RequestInfo;
import org.junit.jupiter.api.Test;

class UserSearchRequestCoverageTest {

    @Test
    void gettersAndSettersCoverAllFields() {
        UserSearchRequest defaults = new UserSearchRequest();
        assertEquals(0, defaults.getPageNumber());
        assertEquals(List.of("name"), defaults.getSort());

        UserSearchRequest request = new UserSearchRequest();
        request.setRequestInfo(new RequestInfo());
        request.setUuid(List.of("u1"));
        request.setId(List.of("id1"));
        request.setUserName("user");
        request.setName("name");
        request.setMobileNumber("999");
        request.setAadhaarNumber("aadhaar");
        request.setPan("pan");
        request.setEmailId("email");
        request.setFuzzyLogic(true);
        request.setActive(true);
        request.setTenantId("pb");
        request.setPageSize(10);
        request.setPageNumber(1);
        request.setSort(List.of("uuid"));
        request.setUserType("EMPLOYEE");
        request.setRoleCodes(List.of("EMP"));

        assertEquals("user", request.getUserName());
        assertEquals(1, request.getPageNumber());
        assertTrue(request.isFuzzyLogic());
        assertEquals(List.of("uuid"), request.getSort());
    }
}