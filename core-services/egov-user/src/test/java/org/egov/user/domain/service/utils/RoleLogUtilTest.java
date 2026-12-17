package org.egov.user.domain.service.utils;

import org.egov.user.domain.model.Role;
import org.egov.user.domain.model.User;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class RoleLogUtilTest {

    @Test
    void collectionSizeLabel_nullAndNonNull() {
        assertEquals("NULL", RoleLogUtil.collectionSizeLabel(null));
        assertEquals("2", RoleLogUtil.collectionSizeLabel(List.of(1, 2)));
        assertEquals("0", RoleLogUtil.collectionSizeLabel(Set.of()));
    }

    @Test
    void collectionSize_andCopySetOrEmpty() {
        assertEquals(0, RoleLogUtil.collectionSize(null));
        assertEquals(2, RoleLogUtil.collectionSize(Set.of("a", "b")));
        assertTrue(RoleLogUtil.copySetOrEmpty(null).isEmpty());
        assertEquals(1, RoleLogUtil.copySetOrEmpty(Set.of("a")).size());
    }

    @Test
    void ensureAndLogNullUserRoles() {
        var user = User.builder().id(1L).uuid("u").roles(null).build();
        RoleLogUtil.ensureDomainUserRolesInitialized(user);
        assertNotNull(user.getRoles());
        RoleLogUtil.logNullUserRoles(User.builder().id(2L).uuid("v").roles(null).build());
        RoleLogUtil.logNullUserRoles(User.builder().id(3L).uuid("w").roles(Set.of()).build());
    }

    @Test
    void mapAuthDomainAndRequestRoles() {
        var authRole = new org.egov.user.web.contract.auth.Role("Name", "CODE", "pb");
        Set<org.egov.user.domain.model.Role> domain = RoleLogUtil.mapAuthRolesToDomain(Set.of(authRole));
        assertEquals(1, domain.size());
        assertTrue(RoleLogUtil.mapAuthRolesToDomain(null).isEmpty());
        assertEquals(1, RoleLogUtil.mapDomainRolesToAuth(domain).size());
        assertTrue(RoleLogUtil.mapDomainRolesToAuth(null).isEmpty());
        assertEquals(1, RoleLogUtil.mapAuthRolesToRequest(Set.of(authRole)).size());
        assertTrue(RoleLogUtil.mapAuthRolesToRequest(null).isEmpty());

        var explicit = Role.builder().code("C").name("N").tenantId("pb").build();
        assertEquals(1, RoleLogUtil.mapDomainRolesToAuth(Set.of(explicit)).size());
    }

    @Test
    void privateConstructor_viaReflection() throws Exception {
        var ctor = RoleLogUtil.class.getDeclaredConstructor();
        ctor.setAccessible(true);
        assertNotNull(ctor.newInstance());
    }
}