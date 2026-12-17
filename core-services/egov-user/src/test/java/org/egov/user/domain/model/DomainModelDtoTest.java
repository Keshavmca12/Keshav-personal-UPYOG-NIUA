package org.egov.user.domain.model;

import org.egov.common.contract.response.ResponseInfo;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DomainModelDtoTest {
    @Test void dtos() {
        assertEquals("m", new SMSRequest("9", "m").getMessage());
        assertNotNull(Email.builder().subject("s").build());
        assertNotNull(new UpdateResponse(new ResponseInfo(), List.of()));
        TokenWrapper tw = new TokenWrapper();
        tw.setAccessToken("t");
        assertEquals("t", tw.getAccessToken());
        assertNotNull(new UserDetail(new SecureUser(org.egov.user.web.contract.auth.User.builder().userName("u").active(true).build()), List.of()));
    }
}
