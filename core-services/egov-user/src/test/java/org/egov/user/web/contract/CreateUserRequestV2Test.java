package org.egov.user.web.contract;

import org.egov.common.contract.request.RequestInfo;
import org.egov.common.contract.request.User;
import org.egov.user.domain.model.enums.UserType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class CreateUserRequestV2Test {

    @Test
    void toDomain_withLoggedInUserInfo() {
        User userInfo = User.builder().id(42L).uuid("logged-in-uuid").build();
        RequestInfo requestInfo = RequestInfo.builder().userInfo(userInfo).build();
        UserRequestV2 userRequest = UserRequestV2.builder()
                .userName("newuser")
                .name("New User")
                .mobileNumber("9999999999")
                .type(UserType.CITIZEN)
                .tenantId("pg")
                .build();
        CreateUserRequestV2 createRequest = new CreateUserRequestV2(requestInfo, userRequest);

        org.egov.user.domain.model.User domain = createRequest.toDomain(true);

        assertEquals("newuser", domain.getUsername());
        assertEquals(Long.valueOf(42L), domain.getLoggedInUserId());
        assertEquals("logged-in-uuid", domain.getLoggedInUserUuid());
    }

    @Test
    void toDomain_withoutUserInfo() {
        RequestInfo requestInfo = RequestInfo.builder().build();
        UserRequestV2 userRequest = UserRequestV2.builder()
                .userName("newuser")
                .name("New User")
                .mobileNumber("9999999999")
                .type(UserType.CITIZEN)
                .build();
        CreateUserRequestV2 createRequest = new CreateUserRequestV2(requestInfo, userRequest);

        org.egov.user.domain.model.User domain = createRequest.toDomain(false);

        assertNull(domain.getLoggedInUserId());
        assertNull(domain.getLoggedInUserUuid());
    }
}