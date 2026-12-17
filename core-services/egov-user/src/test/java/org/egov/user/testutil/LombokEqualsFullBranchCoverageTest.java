package org.egov.user.testutil;

import org.egov.common.contract.request.RequestInfo;
import org.egov.common.contract.response.ErrorField;
import org.egov.common.contract.response.ResponseInfo;
import org.egov.user.domain.model.Address;
import org.egov.user.domain.model.Email;
import org.egov.user.domain.model.EmailRequest;
import org.egov.user.domain.model.LoggedInUserUpdatePasswordRequest;
import org.egov.user.domain.model.NonLoggedInUserUpdatePasswordRequest;
import org.egov.user.domain.model.OtpValidationRequest;
import org.egov.user.domain.model.Role;
import org.egov.user.domain.model.TokenReq;
import org.egov.user.domain.model.TokenRequest;
import org.egov.user.domain.model.enums.UserType;
import org.egov.user.persistence.dto.FailedLoginAttempt;
import org.egov.user.web.contract.RoleRequest;
import org.egov.user.web.errorhandlers.Error;
import org.egov.user.web.errorhandlers.ErrorResponse;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class LombokEqualsFullBranchCoverageTest {

    private static RequestInfo ri() {
        return RequestInfo.builder().apiId("api").build();
    }

    private static void bothWays(Object a, Object b) {
        assertNotEquals(a, b);
        assertNotEquals(b, a);
        a.hashCode();
        b.hashCode();
    }

    @Test
    void domainNonLoggedInPasswordRequest() {
        NonLoggedInUserUpdatePasswordRequest full = NonLoggedInUserUpdatePasswordRequest.builder()
                .otpReference("o").userName("u").newPassword("n").tenantId("t").type(UserType.CITIZEN).build();
        bothWays(full, NonLoggedInUserUpdatePasswordRequest.builder()
                .userName("u").newPassword("n").tenantId("t").type(UserType.CITIZEN).build());
        bothWays(full, NonLoggedInUserUpdatePasswordRequest.builder()
                .otpReference("o").newPassword("n").tenantId("t").type(UserType.CITIZEN).build());
        bothWays(full, NonLoggedInUserUpdatePasswordRequest.builder()
                .otpReference("o").userName("u").tenantId("t").type(UserType.CITIZEN).build());
        bothWays(full, NonLoggedInUserUpdatePasswordRequest.builder()
                .otpReference("o").userName("u").newPassword("n").type(UserType.CITIZEN).build());
        bothWays(full, NonLoggedInUserUpdatePasswordRequest.builder()
                .otpReference("o").userName("u").newPassword("n").tenantId("t").build());
        bothWays(full, NonLoggedInUserUpdatePasswordRequest.builder()
                .otpReference("x").userName("u").newPassword("n").tenantId("t").type(UserType.CITIZEN).build());
    }

    @Test
    void webNonLoggedInPasswordRequest() {
        Supplier<org.egov.user.web.contract.NonLoggedInUserUpdatePasswordRequest> factory = () -> org.egov.user.web.contract.NonLoggedInUserUpdatePasswordRequest.builder()
                .requestInfo(ri()).otpReference("o").userName("u").newPassword("n")
                .tenantId("t").type(UserType.CITIZEN).build();
        EqualsHashCodeBranches.exercise(factory.get(), factory,
                r -> r.setRequestInfo(null), r -> r.setOtpReference(null), r -> r.setType(UserType.EMPLOYEE));
        EqualsHashCodeBranches.mutualNullFieldInequality(factory, r -> r.setRequestInfo(null));
        EqualsHashCodeBranches.mutualNullFieldInequality(factory, r -> r.setOtpReference(null));
        EqualsHashCodeBranches.mutualNullFieldInequality(factory, r -> r.setUserName(null));
        EqualsHashCodeBranches.mutualNullFieldInequality(factory, r -> r.setNewPassword(null));
        EqualsHashCodeBranches.mutualNullFieldInequality(factory, r -> r.setTenantId(null));
        EqualsHashCodeBranches.mutualNullFieldInequality(factory, r -> r.setType(null));
        assertNotEquals(factory.get(), new ExtWebNonLoggedIn());
    }

    static final class ExtWebNonLoggedIn
            extends org.egov.user.web.contract.NonLoggedInUserUpdatePasswordRequest {}

    @Test
    void loggedInPasswordRequest() {
        LoggedInUserUpdatePasswordRequest full = LoggedInUserUpdatePasswordRequest.builder()
                .userName("u").existingPassword("e").newPassword("n").tenantId("t").type(UserType.CITIZEN).build();
        bothWays(full, LoggedInUserUpdatePasswordRequest.builder()
                .existingPassword("e").newPassword("n").tenantId("t").type(UserType.CITIZEN).build());
        bothWays(full, LoggedInUserUpdatePasswordRequest.builder()
                .userName("u").newPassword("n").tenantId("t").type(UserType.CITIZEN).build());
        bothWays(full, LoggedInUserUpdatePasswordRequest.builder()
                .userName("u").existingPassword("e").tenantId("t").type(UserType.CITIZEN).build());
        bothWays(full, LoggedInUserUpdatePasswordRequest.builder()
                .userName("u").existingPassword("e").newPassword("n").type(UserType.CITIZEN).build());
        bothWays(full, LoggedInUserUpdatePasswordRequest.builder()
                .userName("u").existingPassword("e").newPassword("n").tenantId("t").build());
        bothWays(full, LoggedInUserUpdatePasswordRequest.builder()
                .userName("u").existingPassword("e").newPassword("z").tenantId("t").type(UserType.CITIZEN).build());
    }

    @Test
    void tokenReqAndRequest() {
        TokenReq full = TokenReq.builder().code("c").codeVerifier("v").module("m").authToken("t").id("i").build();
        bothWays(full, TokenReq.builder().codeVerifier("v").module("m").authToken("t").id("i").build());
        bothWays(full, TokenReq.builder().code("c").module("m").authToken("t").id("i").build());
        bothWays(full, TokenReq.builder().code("c").codeVerifier("v").authToken("t").id("i").build());
        bothWays(full, TokenReq.builder().code("c").codeVerifier("v").module("m").id("i").build());
        bothWays(full, TokenReq.builder().code("c").codeVerifier("v").module("m").authToken("t").build());
        bothWays(full, TokenReq.builder().code("c").codeVerifier("v").module("m").authToken("t").id("z").build());

        TokenRequest treqFull = TokenRequest.builder().requestInfo(ri()).tokenReq(full).build();
        bothWays(treqFull, TokenRequest.builder().tokenReq(full).build());
        bothWays(treqFull, TokenRequest.builder().requestInfo(ri()).build());
    }

    @Test
    void otpValidationAndEmail() {
        OtpValidationRequest full = OtpValidationRequest.builder().otpReference("o").mobileNumber("9").tenantId("t").build();
        bothWays(full, OtpValidationRequest.builder().mobileNumber("9").tenantId("t").build());
        bothWays(full, OtpValidationRequest.builder().otpReference("o").tenantId("t").build());
        bothWays(full, OtpValidationRequest.builder().otpReference("o").mobileNumber("9").build());

        Supplier<Email> emailFactory = () -> Email.builder().emailTo(Set.of("a@b.com")).subject("s").body("b").isHTML(true).build();
        EqualsHashCodeBranches.mutualNullFieldInequality(emailFactory, r -> r.setEmailTo(null));
        EqualsHashCodeBranches.mutualNullFieldInequality(emailFactory, r -> r.setSubject(null));
        EqualsHashCodeBranches.mutualNullFieldInequality(emailFactory, r -> r.setBody(null));
        bothWays(emailFactory.get(), Email.builder().emailTo(Set.of("a@b.com")).subject("s").body("b").isHTML(false).build());

        EmailRequest erFull = EmailRequest.builder().requestInfo(ri()).email(emailFactory.get()).build();
        bothWays(erFull, EmailRequest.builder().email(emailFactory.get()).build());
        bothWays(erFull, EmailRequest.builder().requestInfo(ri()).build());
    }

    @Test
    void rolesAddressFailedLogin() {
        Role full = Role.builder().code("C").name("N").tenantId("pb").description("d").build();
        bothWays(full, Role.builder().name("N").tenantId("pb").description("d").build());
        bothWays(full, Role.builder().code("C").name("N").description("d").build());
        bothWays(full, Role.builder().code("X").name("N").tenantId("pb").build());

        Address addrFull = Address.builder().id(1L).address("a").city("c").pinCode("1").build();
        bothWays(addrFull, Address.builder().address("a").city("c").pinCode("1").build());
        bothWays(addrFull, Address.builder().id(2L).address("a").city("c").pinCode("1").build());

        FailedLoginAttempt f = new FailedLoginAttempt("u", "ip", 1L, true);
        bothWays(f, new FailedLoginAttempt(null, "ip", 1L, true));
        bothWays(f, new FailedLoginAttempt("u", null, 1L, true));
        bothWays(f, new FailedLoginAttempt("u", "ip", 2L, true));
        bothWays(f, new FailedLoginAttempt("u", "ip", 1L, false));

        RoleRequest rrFull = RoleRequest.builder().code("C").tenantId("pb").name("n").build();
        bothWays(rrFull, RoleRequest.builder().tenantId("pb").name("n").build());
        bothWays(rrFull, RoleRequest.builder().code("C").name("n").build());
        bothWays(rrFull, RoleRequest.builder().code("X").tenantId("pb").name("n").build());
    }

    @Test
    void errorAndResponse() {
        ErrorField ef = ErrorField.builder().code("E").field("f").message("m").build();
        Supplier<Error> errFactory = () -> Error.builder().code(400).message("m").description("d")
                .errorFields(List.of(ef)).fields(new LinkedHashMap<>(Map.of("k", "v"))).build();
        EqualsHashCodeBranches.mutualNullFieldInequality(errFactory, e -> e.setCode(null));
        EqualsHashCodeBranches.mutualNullFieldInequality(errFactory, e -> e.setMessage(null));
        EqualsHashCodeBranches.mutualNullFieldInequality(errFactory, e -> e.setDescription(null));
        EqualsHashCodeBranches.mutualNullFieldInequality(errFactory, e -> e.setErrorFields(null));
        EqualsHashCodeBranches.mutualNullFieldInequality(errFactory, e -> e.setFields(null));
        bothWays(errFactory.get(), Error.builder().code(500).message("m").description("d")
                .errorFields(List.of(ef)).fields(new LinkedHashMap<>(Map.of("k", "v"))).build());
        bothWays(errFactory.get(), Error.builder().code(400).message("m").description("d")
                .errorFields(null).fields(new LinkedHashMap<>()).build());
        bothWays(errFactory.get(), Error.builder().code(400).message("m").description("d")
                .errorFields(List.of(ErrorField.builder().code("X").field("f").message("m").build()))
                .fields(new LinkedHashMap<>(Map.of("k", "v"))).build());

        ResponseInfo ri = ResponseInfo.builder().status("f").build();
        Error err = errFactory.get();
        ErrorResponse er = new ErrorResponse(ri, err);
        bothWays(er, new ErrorResponse(null, err));
        bothWays(er, new ErrorResponse(ri, null));
        assertEquals(er, new ErrorResponse(ResponseInfo.builder().status("f").build(), errFactory.get()));
    }

    @Test
    void webAuthRole() {
        org.egov.user.web.contract.auth.Role full = new org.egov.user.web.contract.auth.Role("N", "C", "pb");
        EqualsHashCodeBranches.mutualNullFieldInequality(() -> new org.egov.user.web.contract.auth.Role("N", "C", "pb"),
                r -> r.setCode(null));
        EqualsHashCodeBranches.mutualNullFieldInequality(() -> new org.egov.user.web.contract.auth.Role("N", "C", "pb"),
                r -> r.setTenantId(null));
        bothWays(full, new org.egov.user.web.contract.auth.Role("N", "X", "pb"));
    }
}