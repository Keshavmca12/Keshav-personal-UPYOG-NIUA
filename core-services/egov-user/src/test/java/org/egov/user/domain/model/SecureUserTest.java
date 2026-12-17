package org.egov.user.domain.model;

import org.egov.user.web.contract.auth.User;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class SecureUserTest {
    @Test void nullUser() { assertThrows(UsernameNotFoundException.class, () -> new SecureUser(null)); }

    @Test void mapsUser() {
        User u = User.builder().userName("u").active(true).tenantId("t")
                .roles(Set.of(new org.egov.user.web.contract.auth.Role(
                        org.egov.user.domain.model.Role.builder().code("ADMIN").build()))).build();
        SecureUser s = new SecureUser(u);
        assertEquals("u", s.getUsername());
        assertEquals(1, s.getRoleCodes().size());
    }

    @Test void inactiveUserNotEnabled() {
        SecureUser s = new SecureUser(User.builder().userName("u").active(false).build());
        assertFalse(s.isEnabled());
        assertTrue(s.getRoleCodes().isEmpty());
    }

    @Test void activeUserWithNullRoles() {
        SecureUser s = new SecureUser(User.builder().userName("u").active(true).roles(null).build());
        assertTrue(s.isEnabled());
        assertTrue(s.getRoleCodes().isEmpty());
        assertTrue(s.isAccountNonLocked());
    }
}
