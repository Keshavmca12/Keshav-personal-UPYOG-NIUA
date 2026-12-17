package org.egov.user.domain.model;

import org.egov.user.domain.exception.InvalidUserCreateException;
import org.egov.user.domain.exception.InvalidUserUpdateException;
import org.egov.user.domain.model.enums.UserType;
import org.egov.user.testutil.EqualsHashCodeBranches;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class LombokModelBranchSweepTest {

    @Test
    void user_validationAndHelperBranches() {
        User invalidCreate = User.builder().username("u").build();
        assertThrows(InvalidUserCreateException.class, invalidCreate::validateNewUser);

        User invalidUpdate = User.builder().tenantId("").build();
        assertThrows(InvalidUserUpdateException.class, invalidUpdate::validateUserModification);

        String longPin = "12345678901";
        User corrInvalid = User.builder().tenantId("pb")
                .correspondenceAddress(Address.builder().pinCode(longPin).build()).build();
        assertTrue(corrInvalid.isCorrespondenceAddressInvalid());
        User permInvalid = User.builder().tenantId("pb")
                .permanentAddress(Address.builder().city("x".repeat(301)).build()).build();
        assertTrue(permInvalid.isPermanentAddressInvalid());

        User listInvalid = User.builder().tenantId("pb")
                .addresses(Set.of(Address.builder().pinCode(longPin).build())).build();
        assertTrue(listInvalid.isAddressesInvalid());

        User same = User.builder().id(1L).uuid("u").loggedInUserId(1L).loggedInUserUuid("u").build();
        assertFalse(same.isLoggedInUserDifferentFromUpdatedUser());
        User diff = User.builder().id(1L).uuid("u").loggedInUserId(2L).loggedInUserUuid("u").build();
        assertTrue(diff.isLoggedInUserDifferentFromUpdatedUser());

        User bothAddr = User.builder()
                .correspondenceAddress(Address.builder().address("a").city("c").pinCode("1").build())
                .permanentAddress(Address.builder().address("a").city("c").pinCode("1").build())
                .build();
        assertEquals(2, bothAddr.getPermanentAndCorrespondenceAddresses().size());

        Address longAddr = Address.builder().address("x".repeat(301)).build();
        assertTrue(longAddr.isInvalid());
    }

    @Test
    void address_equalsById() {
        Address base = Address.builder().id(1L).city("c").build();
        EqualsHashCodeBranches.exercise(base, () -> Address.builder().id(1L).city("x").build(),
                a -> a.setId(2L));
    }

    @Test
    void secureUser_enabledBranches() {
        var active = org.egov.user.web.contract.auth.User.builder().userName("u").active(true).tenantId("pb")
                .roles(Set.of(new org.egov.user.web.contract.auth.Role("N", "C", "pb"))).build();
        assertTrue(new SecureUser(active).isEnabled());
        var inactive = org.egov.user.web.contract.auth.User.builder().userName("u").active(false).tenantId("pb").build();
        assertFalse(new SecureUser(inactive).isEnabled());
        assertFalse(new SecureUser(inactive).isAccountNonLocked());
        assertTrue(new SecureUser(active).getRoleCodes().contains("C"));
    }
}