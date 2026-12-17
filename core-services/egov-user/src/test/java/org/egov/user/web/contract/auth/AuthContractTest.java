package org.egov.user.web.contract.auth;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AuthContractTest {
    @Test void rolesNeverNull() {
        assertNotNull(User.builder().userName("u").roles(null).build().getRoles());
    }

    @Test void roleFromDomain() {
        assertEquals("A", new Role(org.egov.user.domain.model.Role.builder().code("A").name("n").tenantId("t").build()).getCode());
    }

    @Test void actionFromDomainAndBuilder() {
        org.egov.user.domain.model.Action domain = org.egov.user.domain.model.Action.builder()
                .name("n").url("/u").displayName("d").orderNumber(1)
                .queryParams("q").parentModule("p").serviceCode("s").build();
        Action contract = new Action(domain);
        assertEquals("n", contract.getName());
        Action built = Action.builder().name("n").url("/u").displayName("d").orderNumber(1)
                .queryParams("q").parentModule("p").serviceCode("s").build();
        assertEquals("/u", built.getUrl());
    }

    @Test void userBuilderFields() {
        User u = User.builder().id(1L).userName("u").name("n").mobileNumber("9").emailId("e@e.com")
                .locale("en").type("CITIZEN").active(true).tenantId("pb").uuid("uuid")
                .roles(java.util.Set.of(new Role("N", "C", "pb"))).build();
        assertEquals("uuid", u.getUuid());
        assertEquals(1, u.getRoles().size());
    }
}
