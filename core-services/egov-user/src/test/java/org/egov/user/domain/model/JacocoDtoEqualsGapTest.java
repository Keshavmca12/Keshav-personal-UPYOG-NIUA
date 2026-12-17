package org.egov.user.domain.model;

import org.egov.common.contract.request.RequestInfo;
import org.egov.user.domain.model.enums.UserType;
import org.egov.user.persistence.dto.FailedLoginAttempt;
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

/** Additional equals/hashCode branch coverage for Lombok DTOs. */
class JacocoDtoEqualsGapTest {

    @Test
    void email_nullFieldPairs() {
        Email full = Email.builder().emailTo(Set.of("a@b.com")).subject("s").body("b").isHTML(true).build();
        assertNotEquals(full, Email.builder().subject("s").body("b").isHTML(true).build());
        assertNotEquals(full, Email.builder().emailTo(Set.of("a@b.com")).body("b").isHTML(true).build());
        assertNotEquals(full, Email.builder().emailTo(Set.of("a@b.com")).subject("s").isHTML(true).build());
        assertNotEquals(full, Email.builder().emailTo(Set.of("a@b.com")).subject("s").body("b").isHTML(false).build());
        assertEquals(full.hashCode(), Email.builder().emailTo(Set.of("a@b.com")).subject("s").body("b").isHTML(true).build().hashCode());
    }

    @Test
    void tokenReq_nullFieldPairs() {
        TokenReq full = TokenReq.builder().code("c").codeVerifier("v").module("m").authToken("t").id("i").build();
        assertNotEquals(full, TokenReq.builder().codeVerifier("v").module("m").authToken("t").id("i").build());
        assertNotEquals(full, TokenReq.builder().code("c").module("m").authToken("t").id("i").build());
        assertNotEquals(full, TokenReq.builder().code("c").codeVerifier("v").authToken("t").id("i").build());
        assertNotEquals(full, TokenReq.builder().code("c").codeVerifier("v").module("m").id("i").build());
        assertNotEquals(full, TokenReq.builder().code("c").codeVerifier("v").module("m").authToken("t").build());
    }

    @Test
    void emailRequest_tokenRequest_failedLogin() {
        RequestInfo ri = RequestInfo.builder().apiId("a").build();
        Email email = Email.builder().subject("s").build();
        EmailRequest er = EmailRequest.builder().requestInfo(ri).email(email).build();
        assertNotEquals(er, EmailRequest.builder().email(email).build());
        assertNotEquals(er, EmailRequest.builder().requestInfo(ri).build());

        TokenReq tr = TokenReq.builder().code("c").build();
        TokenRequest treq = TokenRequest.builder().requestInfo(ri).tokenReq(tr).build();
        assertNotEquals(treq, TokenRequest.builder().tokenReq(tr).build());

        FailedLoginAttempt f = new FailedLoginAttempt("u", "ip", 1L, true);
        assertNotEquals(f, new FailedLoginAttempt(null, "ip", 1L, true));
        assertNotEquals(f, new FailedLoginAttempt("u", null, 1L, true));
    }

    @Test
    void passwordUpdateRequests_nullPairs() {
        NonLoggedInUserUpdatePasswordRequest nl = NonLoggedInUserUpdatePasswordRequest.builder()
                .otpReference("o").userName("u").newPassword("n").tenantId("t").type(UserType.CITIZEN).build();
        assertNotEquals(nl, NonLoggedInUserUpdatePasswordRequest.builder()
                .userName("u").newPassword("n").tenantId("t").type(UserType.CITIZEN).build());

        LoggedInUserUpdatePasswordRequest li = LoggedInUserUpdatePasswordRequest.builder()
                .userName("u").existingPassword("e").newPassword("n").tenantId("t").type(UserType.CITIZEN).build();
        assertNotEquals(li, LoggedInUserUpdatePasswordRequest.builder()
                .existingPassword("e").newPassword("n").tenantId("t").type(UserType.CITIZEN).build());
    }

    @Test
    void otpValidationRoleErrorContracts() {
        OtpValidationRequest o = OtpValidationRequest.builder().otpReference("o").mobileNumber("9").tenantId("t").build();
        assertNotEquals(o, OtpValidationRequest.builder().mobileNumber("9").tenantId("t").build());

        org.egov.user.domain.model.Role r = org.egov.user.domain.model.Role.builder().code("C").name("N").tenantId("pb").build();
        assertNotEquals(r, org.egov.user.domain.model.Role.builder().name("N").tenantId("pb").build());
        assertNotEquals(r, org.egov.user.domain.model.Role.builder().code("X").name("N").tenantId("pb").build());

        ErrorField ef = ErrorField.builder().code("E").field("f").message("m").build();
        Error err = Error.builder().code(400).message("m").description("d").errorFields(List.of(ef))
                .fields(new LinkedHashMap<>()).build();
        assertNotEquals(err, Error.builder().message("m").description("d").errorFields(List.of(ef)).fields(new LinkedHashMap<>()).build());
        ErrorResponse er = new ErrorResponse(ResponseInfo.builder().status("f").build(), err);
        assertNotEquals(er, new ErrorResponse(null, err));

        RoleRequest rr = RoleRequest.builder().code("C").tenantId("pb").build();
        assertNotEquals(rr, RoleRequest.builder().tenantId("pb").build());

        Role authRole = new Role("N", "C", "pb");
        assertNotEquals(authRole, new Role("N", null, "pb"));
    }
}