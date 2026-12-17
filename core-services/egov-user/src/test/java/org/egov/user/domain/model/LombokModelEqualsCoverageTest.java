package org.egov.user.domain.model;

import org.egov.common.contract.request.RequestInfo;
import org.egov.user.domain.model.enums.UserType;
import org.egov.user.persistence.dto.FailedLoginAttempt;
import org.egov.user.testutil.EqualsHashCodeBranches;
import org.egov.user.web.contract.RoleRequest;
import org.egov.user.web.contract.auth.Role;
import org.egov.user.web.errorhandlers.Error;
import org.egov.user.web.errorhandlers.ErrorResponse;
import org.junit.jupiter.api.Test;
import org.egov.common.contract.response.ErrorField;
import org.egov.common.contract.response.ResponseInfo;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class LombokModelEqualsCoverageTest {

    private static TokenReq tokenReqFull() {
        return TokenReq.builder()
                .code("code").codeVerifier("verifier").module("mod").authToken("tok").id("id1").build();
    }

    @Test
    void tokenReq_allEqualsBranches() {
        TokenReq full = tokenReqFull();
        EqualsHashCodeBranches.exercise(full, LombokModelEqualsCoverageTest::tokenReqFull,
                t -> t.setCode("other"),
                t -> t.setCodeVerifier("x"),
                t -> t.setModule("y"),
                t -> t.setAuthToken("z"),
                t -> t.setId("w"),
                t -> t.setCode(null));
    }

    @Test
    void email_allEqualsBranches() {
        Email full = Email.builder()
                .emailTo(Set.of("a@b.com", "c@d.com")).subject("sub").body("body").isHTML(true).build();
        EqualsHashCodeBranches.exercise(full, () -> Email.builder()
                        .emailTo(Set.of("a@b.com", "c@d.com")).subject("sub").body("body").isHTML(true).build(),
                e -> e.setSubject("x"),
                e -> e.setBody("y"),
                e -> e.setEmailTo(Set.of("z@z.com")),
                e -> e.setHTML(false),
                e -> e.setEmailTo(null),
                e -> e.setSubject(null));
    }

    @Test
    void emailRequest_tokenRequest_failedLoginAttempt() {
        RequestInfo ri = RequestInfo.builder().apiId("api").build();
        Email email = Email.builder().subject("s").body("b").build();
        EmailRequest full = EmailRequest.builder().requestInfo(ri).email(email).build();
        EqualsHashCodeBranches.exercise(full, () -> EmailRequest.builder().requestInfo(ri).email(email).build(),
                r -> r.setRequestInfo(null),
                r -> r.setEmail(null),
                r -> r.setEmail(Email.builder().subject("other").build()));

        TokenReq tr = TokenReq.builder().code("c").build();
        TokenRequest trFull = TokenRequest.builder().requestInfo(ri).tokenReq(tr).build();
        EqualsHashCodeBranches.exercise(trFull, () -> TokenRequest.builder().requestInfo(ri).tokenReq(tr).build(),
                t -> t.setTokenReq(null),
                t -> t.setRequestInfo(null),
                t -> t.setTokenReq(TokenReq.builder().code("other").build()));

        FailedLoginAttempt fla = new FailedLoginAttempt("u", "1.1.1.1", 1L, true);
        EqualsHashCodeBranches.exercise(fla, () -> new FailedLoginAttempt("u", "1.1.1.1", 1L, true),
                f -> f.setUserUuid("x"),
                f -> f.setIp("2.2.2.2"),
                f -> f.setAttemptDate(2L),
                f -> f.setActive(false),
                f -> f.setUserUuid(null));
    }

    @Test
    void domainNonLoggedInPasswordRequest_equalsAndValidate() {
        NonLoggedInUserUpdatePasswordRequest full = NonLoggedInUserUpdatePasswordRequest.builder()
                .otpReference("o").userName("u").newPassword("n").tenantId("pb").type(UserType.CITIZEN).build();
        assertNotEquals(full, NonLoggedInUserUpdatePasswordRequest.builder()
                .otpReference("x").userName("u").newPassword("n").tenantId("pb").type(UserType.CITIZEN).build());
        EqualsHashCodeBranches.exercise(full, () -> NonLoggedInUserUpdatePasswordRequest.builder()
                .otpReference("o").userName("u").newPassword("n").tenantId("pb").type(UserType.CITIZEN).build());
        full.validate();
        NonLoggedInUserUpdatePasswordRequest bad = NonLoggedInUserUpdatePasswordRequest.builder()
                .otpReference("o").userName(null).newPassword("n").tenantId("pb").type(UserType.CITIZEN).build();
        assertThrows(org.egov.user.domain.exception.InvalidNonLoggedInUserUpdatePasswordRequestException.class, bad::validate);
    }

    @Test
    void loggedInPasswordRequest_equalsBranches() {
        LoggedInUserUpdatePasswordRequest full = LoggedInUserUpdatePasswordRequest.builder()
                .userName("u").existingPassword("e").newPassword("n").tenantId("pb").type(UserType.CITIZEN).build();
        assertNotEquals(full, LoggedInUserUpdatePasswordRequest.builder()
                .userName("u").existingPassword("x").newPassword("n").tenantId("pb").type(UserType.CITIZEN).build());
        EqualsHashCodeBranches.exercise(full, () -> LoggedInUserUpdatePasswordRequest.builder()
                .userName("u").existingPassword("e").newPassword("n").tenantId("pb").type(UserType.CITIZEN).build());
    }

    @Test
    void otpValidationRequest_equalsBranches() {
        OtpValidationRequest full = OtpValidationRequest.builder()
                .otpReference("o").mobileNumber("9").tenantId("pb").build();
        EqualsHashCodeBranches.exercise(full, () -> OtpValidationRequest.builder()
                .otpReference("o").mobileNumber("9").tenantId("pb").build());
        assertNotEquals(full, OtpValidationRequest.builder().otpReference("x").mobileNumber("9").tenantId("pb").build());
        assertNotEquals(full, OtpValidationRequest.builder().otpReference(null).mobileNumber("9").tenantId("pb").build());
    }

    private static Error sampleError() {
        ErrorField field = ErrorField.builder().code("E").field("f").message("m").build();
        return Error.builder().code(400).message("msg").description("d").errorFields(List.of(field))
                .fields(new LinkedHashMap<>(java.util.Map.of("k", "v"))).build();
    }

    @Test
    void webErrorAndRoleContracts() {
        Error full = sampleError();
        EqualsHashCodeBranches.exercise(full, LombokModelEqualsCoverageTest::sampleError,
                e -> e.setCode(401),
                e -> e.setMessage("other"),
                e -> e.setDescription("x"),
                e -> e.setErrorFields(List.of()),
                e -> e.setFields(null),
                e -> e.setCode(null));

        ResponseInfo ri = ResponseInfo.builder().status("failed").build();
        ErrorResponse erFull = new ErrorResponse(ri, full);
        EqualsHashCodeBranches.exercise(erFull, () -> new ErrorResponse(ri, sampleError()),
                r -> r.setResponseInfo(null),
                r -> r.setError(null),
                r -> r.setError(Error.builder().code(500).message("other").build()));

        Role roleFull = new Role("N", "C", "pb");
        EqualsHashCodeBranches.exercise(roleFull, () -> new Role("N", "C", "pb"));
        assertNotEquals(roleFull, new Role("N", "X", "pb"));
        assertEquals(roleFull, new Role("OtherName", "C", "pb"));

        RoleRequest rrFull = RoleRequest.builder().code("C").name("N").tenantId("pb").build();
        EqualsHashCodeBranches.exercise(rrFull, () -> RoleRequest.builder().code("C").name("N").tenantId("pb").build());
        assertNotEquals(rrFull, RoleRequest.builder().code("X").name("N").tenantId("pb").build());
    }

    @Test
    void webNonLoggedInPasswordContract_equals() {
        RequestInfo ri = RequestInfo.builder().apiId("user").build();
        org.egov.user.web.contract.NonLoggedInUserUpdatePasswordRequest full =
                org.egov.user.web.contract.NonLoggedInUserUpdatePasswordRequest.builder()
                        .requestInfo(ri).otpReference("o").userName("u").newPassword("n")
                        .tenantId("pb.amritsar").type(UserType.CITIZEN).build();
        EqualsHashCodeBranches.exercise(full, () -> org.egov.user.web.contract.NonLoggedInUserUpdatePasswordRequest.builder()
                        .requestInfo(ri).otpReference("o").userName("u").newPassword("n")
                        .tenantId("pb.amritsar").type(UserType.CITIZEN).build(),
                r -> r.setOtpReference("x"),
                r -> r.setUserName("y"),
                r -> r.setNewPassword("z"),
                r -> r.setTenantId("t"),
                r -> r.setType(UserType.EMPLOYEE),
                r -> r.setRequestInfo(null));
        assertNotNull(full.toDomain());
    }
}