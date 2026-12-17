package org.egov.user.persistence.dto;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PersistenceDtoCoverageTest {

    @Test
    void action_andResponse() {
        Action action = Action.builder().name("N").url("/u").displayName("D").orderNumber(1)
                .queryParams("q").parentModule("p").serviceCode("s").build();
        assertEquals("N", action.getName());
        Action copy = Action.builder().name("N").url("/u").displayName("D").orderNumber(1)
                .queryParams("q").parentModule("p").serviceCode("s").build();
        assertEquals("/u", copy.getUrl());
        assertNotNull(action.toDomain());

        ActionResponse ar = new ActionResponse(java.util.List.of(action));
        assertEquals(1, ar.getActions().size());
        assertEquals(1, ar.toDomainActions().size());

        ActionRequest req = ActionRequest.builder().roleCodes(java.util.List.of("ADMIN")).tenantId("pb").build();
        assertEquals("ADMIN", req.getRoleCodes().get(0));
    }

    @Test
    void otpDtos() {
        Otp otp = Otp.builder().validationSuccessful(true).uuid("u").tenantId("pb").identity("999").build();
        assertTrue(otp.isValidationComplete("999"));

        OtpRequest or = new OtpRequest(otp);
        assertSame(otp, or.getOtp());

        OtpResponse resp = new OtpResponse(otp,
                org.egov.common.contract.response.ResponseInfo.builder().status("s").build());
        assertEquals("s", resp.getResponseInfo().getStatus());
        assertTrue(resp.isValidationComplete("999"));
    }
}