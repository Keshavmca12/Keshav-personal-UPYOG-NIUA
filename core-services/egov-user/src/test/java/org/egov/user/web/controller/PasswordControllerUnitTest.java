package org.egov.user.web.controller;

import org.egov.common.contract.request.RequestInfo;
import org.egov.common.contract.request.User;
import org.egov.user.domain.service.UserService;
import org.egov.user.web.contract.LoggedInUserUpdatePasswordRequest;
import org.egov.user.web.contract.NonLoggedInUserUpdatePasswordRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class PasswordControllerUnitTest {
    @Mock private UserService userService;
    @InjectMocks private PasswordController controller;

    @Test void updatePassword_delegatesToUserService() {
        LoggedInUserUpdatePasswordRequest request = LoggedInUserUpdatePasswordRequest.builder()
                .existingPassword("old").newPassword("new").tenantId("pg")
                .requestInfo(RequestInfo.builder().userInfo(User.builder().userName("user").build()).build()).build();
        var response = controller.updatePassword(request);
        verify(userService).updatePasswordForLoggedInUser(request.toDomain());
        assertEquals("200", response.getResponseInfo().getStatus());
    }

    @Test void updatePasswordForNonLoggedInUser_delegatesToUserService() {
        RequestInfo requestInfo = RequestInfo.builder().build();
        NonLoggedInUserUpdatePasswordRequest request = NonLoggedInUserUpdatePasswordRequest.builder()
                .userName("user").tenantId("pg").newPassword("new").otpReference("otp").requestInfo(requestInfo).build();
        controller.updatePasswordForNonLoggedInUser(request);
        verify(userService).updatePasswordForNonLoggedInUser(request.toDomain(), requestInfo);
    }
}
