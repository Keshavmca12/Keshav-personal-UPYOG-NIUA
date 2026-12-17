package org.egov.user.web.contract;

import org.egov.common.contract.request.RequestInfo;
import org.egov.user.domain.model.enums.UserType;
import org.egov.user.testutil.EqualsHashCodeBranches;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class WebDtoEqualsBranchCoverageTest {

    @Test
    void nonLoggedInUpdatePasswordRequest_equalsAllBranches() {
        RequestInfo ri = RequestInfo.builder().apiId("u").build();
        NonLoggedInUserUpdatePasswordRequest base = NonLoggedInUserUpdatePasswordRequest.builder()
                .requestInfo(ri).otpReference("o").userName("u").newPassword("n")
                .tenantId("pb.amritsar").type(UserType.CITIZEN).build();
        EqualsHashCodeBranches.exercise(base, () -> NonLoggedInUserUpdatePasswordRequest.builder()
                .requestInfo(ri).otpReference("o").userName("u").newPassword("n")
                .tenantId("pb.amritsar").type(UserType.CITIZEN).build(),
                r -> r.setRequestInfo(null),
                r -> r.setOtpReference(null),
                r -> r.setUserName(null),
                r -> r.setNewPassword(null),
                r -> r.setTenantId(null),
                r -> r.setType(null),
                r -> r.setOtpReference("x"));
        assertNotEquals(base, NonLoggedInUserUpdatePasswordRequest.builder()
                .requestInfo(null).otpReference("o").userName("u").newPassword("n")
                .tenantId("pb.amritsar").type(UserType.CITIZEN).build());
    }
}