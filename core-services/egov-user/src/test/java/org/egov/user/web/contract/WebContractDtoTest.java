package org.egov.user.web.contract;

import org.egov.common.contract.request.RequestInfo;
import org.egov.common.contract.request.User;
import org.egov.common.contract.response.ResponseInfo;
import org.egov.user.domain.model.enums.UserType;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class WebContractDtoTest {
    @Test void wrappers() {
        UserRequest ur = UserRequest.builder().userName("u").name("n").build();
        RequestInfo ri = RequestInfo.builder().userInfo(User.builder().id(1L).uuid("u").build()).build();
        assertNotNull(new CreateUserRequest(ri, ur).toDomain(true));
        assertNotNull(new CreateUserRequestV2(ri, UserRequestV2.builder().userName("u").name("n").build()).toDomain(true));
        assertNotNull(new UserSearchResponse(new ResponseInfo(), List.of()));
        assertEquals(1, new UserResponse(new ResponseInfo(), List.of(ur)).getUser().size());
        assertNotNull(new AddressRequest());
        assertNotNull(new AddressResponse(new ResponseInfo(), List.of()));
        assertNotNull(Otp.builder().userType(UserType.CITIZEN).validationSuccessful(true).build());
    }
}
