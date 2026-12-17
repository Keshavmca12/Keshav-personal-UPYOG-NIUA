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
}
