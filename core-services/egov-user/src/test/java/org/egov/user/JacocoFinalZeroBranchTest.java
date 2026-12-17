package org.egov.user;

import org.egov.user.domain.model.*;
import org.egov.user.domain.model.enums.AddressType;
import org.egov.user.domain.model.enums.UserType;
import org.egov.user.domain.service.utils.RoleLogUtil;
import org.egov.user.web.contract.UserSearchResponseContent;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** Closes remaining bundle branch gaps on model/DTO helpers. */
class JacocoFinalZeroBranchTest {

    @Test
    void user_validationModification_orBranches() {
        User valid = User.builder().tenantId("pb")
                .correspondenceAddress(Address.builder().address("a").city("c").pinCode("1").build()).build();
        assertDoesNotThrow(valid::validateUserModification);

        User permInvalid = User.builder().tenantId("pb")
                .permanentAddress(Address.builder().address("x".repeat(301)).build()).build();
        assertThrows(org.egov.user.domain.exception.InvalidUserUpdateException.class, permInvalid::validateUserModification);

        User nullPermOk = User.builder().tenantId("pb").permanentAddress(null).build();
        assertDoesNotThrow(nullPermOk::validateUserModification);

        User addrInvalid = User.builder().tenantId("pb")
                .addresses(new HashSet<>(Set.of(Address.builder().address("x".repeat(301)).build()))).build();
        assertTrue(addrInvalid.isAddressesInvalid());

        User permOnly = User.builder()
                .permanentAddress(Address.builder().address("a").city("c").pinCode("1").build()).build();
        assertEquals(1, permOnly.getPermanentAndCorrespondenceAddresses().size());
    }

    @Test
    void user_permanentAndAddressInvalidBranches() {
        User permBad = User.builder().permanentAddress(Address.builder().address("x".repeat(301)).build()).build();
        assertTrue(permBad.isPermanentAddressInvalid());
        HashSet<Address> mixed = new HashSet<>();
        mixed.add(Address.builder().address("ok").city("c").pinCode("1").build());
        mixed.add(null);
        User addrSet = User.builder().addresses(mixed).build();
        assertFalse(addrSet.isAddressesInvalid());
        User permOnly = User.builder().permanentAddress(Address.builder().pinCode("1").build()).build();
        assertEquals(1, permOnly.getPermanentAndCorrespondenceAddresses().size());
        assertFalse(User.builder().build().isPermanentAddressInvalid());
    }

    @Test
    void address_pinCityAddressInvalidOrBranches() {
        Address noPin = Address.builder().pinCode(null).build();
        assertFalse((Boolean) ReflectionTestUtils.invokeMethod(noPin, "isInvalid"));
        assertTrue(Address.builder().address("line").build().isNotEmpty());
        Address shortAddr = Address.builder().address("short").build();
        assertFalse((Boolean) ReflectionTestUtils.invokeMethod(shortAddr, "isInvalid"));
    }

    @Test
    void secureUser_accountAndRoles() {
        var active = org.egov.user.web.contract.auth.User.builder().userName("u").active(true)
                .roles(Set.of(new org.egov.user.web.contract.auth.Role("N", "C", "pb"))).build();
        assertTrue(new SecureUser(active).isAccountNonLocked());
        assertEquals(1, new SecureUser(active).getRoleCodes().size());
        var nullRoles = org.egov.user.web.contract.auth.User.builder().userName("u").active(true).roles(null).build();
        assertTrue(new SecureUser(nullRoles).getRoleCodes().isEmpty());
    }

    @Test
    void userSearchResponseContent_addressMappingOrBranches() {
        UserSearchResponseContent pinOnly = new UserSearchResponseContent();
        pinOnly.setPermanentPinCode("1");
        assertNotNull(pinOnly.toUser().getPermanentAddress());
        UserSearchResponseContent corrLine = new UserSearchResponseContent();
        corrLine.setCorrespondenceAddress("line");
        assertNotNull(corrLine.toUser().getCorrespondenceAddress());
    }

    @Test
    void roleLogUtil_extendedHelpers() {
        assertEquals("pb", RoleLogUtil.resolveStateLevelTenant(true, "pb.city"));
        assertNull(RoleLogUtil.resolveStateLevelTenant(true, null));
        assertEquals("pb.city", RoleLogUtil.resolveStateLevelTenant(false, "pb.city"));
        assertFalse(RoleLogUtil.looksDecrypted("1|enc"));
        assertTrue(RoleLogUtil.looksDecrypted("plain"));
        assertNull(RoleLogUtil.mapAuthRolesToDomainNullable(null));
        var withRoles = User.builder().roles(Set.of(Role.builder().code("C").build())).build();
        RoleLogUtil.ensureDomainUserRolesInitialized(withRoles);
        RoleLogUtil.logNullUserRoles(null);
        RoleLogUtil.logNullUserRoles(User.builder().uuid("u").roles(Set.of()).build());
        RoleLogUtil.logNullUserRoles(User.builder().uuid("u").roles(null).build());
        assertTrue(RoleLogUtil.mapAuthRolesToDomain(Collections.emptySet()).isEmpty());
    }
}