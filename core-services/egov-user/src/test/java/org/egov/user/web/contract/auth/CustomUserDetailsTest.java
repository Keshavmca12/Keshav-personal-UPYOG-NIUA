package org.egov.user.web.contract.auth;

import org.egov.user.domain.model.SecureUser;
import org.egov.user.domain.model.UserDetail;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class CustomUserDetailsTest {
    @Test void fromUserDetail() {
        User au = User.builder().id(1L).userName("u").name("n").active(true).tenantId("t").uuid("id")
                .roles(Set.of(new Role(org.egov.user.domain.model.Role.builder().code("CITIZEN").build()))).build();
        CustomUserDetails d = new CustomUserDetails(new UserDetail(new SecureUser(au), List.of()));
        assertEquals(1L, d.getId());
        assertEquals("u", d.getUserName());
    }

    @Test
    void gettersSetters() {
        CustomUserDetails d = new CustomUserDetails(new UserDetail(new SecureUser(
                User.builder().id(2L).userName("u2").name("n").mobileNumber("9").emailId("e").locale("en")
                        .type("EMPLOYEE").active(false).tenantId("t").uuid("id2").roles(Set.of()).build()), List.of()));
        d.setActions(List.of(new Action(org.egov.user.domain.model.Action.builder().name("a").url("/").build())));
        assertEquals(1, d.getActions().size());
        assertEquals("id2", d.getUuid());
        assertEquals("n", d.getName());
        assertFalse(d.isActive());
    }
}
