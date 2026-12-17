package org.egov.user.domain.model;

import org.egov.user.domain.exception.InvalidUserCreateException;
import org.egov.user.domain.exception.InvalidUserUpdateException;
import org.egov.user.domain.model.enums.AddressType;
import org.egov.user.domain.model.enums.Gender;
import org.egov.user.domain.model.enums.UserType;
import org.junit.jupiter.api.Test;

import java.util.Date;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class UserModelBranchCoverageTest {

    private static User validBase() {
        User u = User.builder().username("u").name("n").mobileNumber("9").active(true).type(UserType.CITIZEN)
                .tenantId("t").otpReference("o").roles(Set.of(Role.builder().code("C").build()))
                .correspondenceAddress(validAddress()).build();
        u.setMobileValidationMandatory(true);
        return u;
    }

    private static Address validAddress() {
        return Address.builder().type(AddressType.CORRESPONDENCE).address("a").city("c").pinCode("1").build();
    }

    @Test
    void permanentAddressAndDualAddressListBranches() {
        assertFalse(User.builder().permanentAddress(null).build().isPermanentAddressInvalid());
        assertFalse(User.builder().permanentAddress(validAddress()).build().isPermanentAddressInvalid());
        User dual = User.builder()
                .correspondenceAddress(Address.builder().city("c").build())
                .permanentAddress(Address.builder().pinCode("1").build()).build();
        assertEquals(2, dual.getPermanentAndCorrespondenceAddresses().size());
        assertEquals(1, User.builder().permanentAddress(Address.builder().pinCode("1").build()).build()
                .getPermanentAndCorrespondenceAddresses().size());
        assertEquals(1, User.builder().correspondenceAddress(Address.builder().city("c").build()).build()
                .getPermanentAndCorrespondenceAddresses().size());
    }

    @Test
    void validateNewUser_eachFailureBranch() {
        assertThrows(InvalidUserCreateException.class, () -> validBase().toBuilder().username(null).build().validateNewUser());
        assertThrows(InvalidUserCreateException.class, () -> validBase().toBuilder().name(null).build().validateNewUser(true));
        assertDoesNotThrow(() -> validBase().toBuilder().name(null).build().validateNewUser(false));
        User noMobile = validBase();
        noMobile.setMobileNumber(null);
        assertThrows(InvalidUserCreateException.class, () -> noMobile.validateNewUser());
        assertThrows(InvalidUserCreateException.class, () -> validBase().toBuilder().active(null).build().validateNewUser());
        assertThrows(InvalidUserCreateException.class, () -> validBase().toBuilder().type(null).build().validateNewUser());
        assertThrows(InvalidUserCreateException.class, () -> validBase().toBuilder()
                .permanentAddress(Address.builder().city("x".repeat(301)).build()).build().validateNewUser());
        assertThrows(InvalidUserCreateException.class, () -> validBase().toBuilder()
                .correspondenceAddress(Address.builder().pinCode("x".repeat(11)).build()).build().validateNewUser());
        assertThrows(InvalidUserCreateException.class, () -> validBase().toBuilder().roles(Set.of()).build().validateNewUser());
        User otpMissing = validBase();
        otpMissing.setOtpValidationMandatory(true);
        otpMissing.setOtpReference(null);
        assertThrows(InvalidUserCreateException.class, () -> otpMissing.validateNewUser());
        assertThrows(InvalidUserCreateException.class, () -> validBase().toBuilder().tenantId(null).build().validateNewUser());
    }

    @Test
    void validateNewUserV2_andSimple_andModification() {
        User withBadAddress = validBase().toBuilder()
                .addresses(Set.of(Address.builder().address("x".repeat(301)).city("c").pinCode("1").build()))
                .correspondenceAddress(null).build();
        assertThrows(InvalidUserCreateException.class, () -> withBadAddress.validateNewUserV2(true));
        assertDoesNotThrow(() -> validBase().validateNewUserV2Simple(true));
        assertThrows(InvalidUserUpdateException.class, () -> validBase().toBuilder().tenantId(null).build().validateUserModification());
        assertThrows(InvalidUserUpdateException.class, () -> validBase().toBuilder()
                .correspondenceAddress(Address.builder().city("x".repeat(301)).build()).build().validateUserModification());
    }

    @Test
    void validateNewUserV2_eachOrBranch() {
        assertThrows(InvalidUserCreateException.class, () -> validBase().toBuilder().username("").build().validateNewUserV2(true));
        assertThrows(InvalidUserCreateException.class, () -> validBase().toBuilder().name(null).build().validateNewUserV2(true));
        assertDoesNotThrow(() -> validBase().toBuilder().name(null).build().validateNewUserV2(false));
        User noMobile = validBase();
        noMobile.setMobileNumber(null);
        assertThrows(InvalidUserCreateException.class, () -> noMobile.validateNewUserV2(true));
        assertThrows(InvalidUserCreateException.class, () -> validBase().toBuilder().active(null).build().validateNewUserV2(true));
        assertThrows(InvalidUserCreateException.class, () -> validBase().toBuilder().type(null).build().validateNewUserV2(true));
        assertThrows(InvalidUserCreateException.class, () -> validBase().toBuilder().roles(Set.of()).build().validateNewUserV2(true));
        User otpMissing = validBase();
        otpMissing.setOtpValidationMandatory(true);
        otpMissing.setOtpReference(null);
        assertThrows(InvalidUserCreateException.class, () -> otpMissing.validateNewUserV2(true));
        assertThrows(InvalidUserCreateException.class, () -> validBase().toBuilder().tenantId(null).build().validateNewUserV2(true));
        assertDoesNotThrow(() -> validBase().toBuilder().addresses(null).build().validateNewUserV2(true));
        assertDoesNotThrow(() -> validBase().toBuilder().addresses(Set.of()).build().validateNewUserV2(true));
        Set<Address> badAddrSet = new HashSet<>();
        badAddrSet.add(null);
        badAddrSet.add(Address.builder().city("x".repeat(301)).build());
        assertThrows(InvalidUserCreateException.class, () -> validBase().toBuilder()
                .addresses(badAddrSet).build().validateNewUserV2(true));
    }

    @Test
    void validateNewUserV2Simple_eachOrBranch() {
        assertThrows(InvalidUserCreateException.class, () -> validBase().toBuilder().username("").build().validateNewUserV2Simple(true));
        assertThrows(InvalidUserCreateException.class, () -> validBase().toBuilder().name(null).build().validateNewUserV2Simple(true));
        assertDoesNotThrow(() -> validBase().toBuilder().name(null).build().validateNewUserV2Simple(false));
        User noMobile = validBase();
        noMobile.setMobileNumber(null);
        assertThrows(InvalidUserCreateException.class, () -> noMobile.validateNewUserV2Simple(true));
        assertThrows(InvalidUserCreateException.class, () -> validBase().toBuilder().active(null).build().validateNewUserV2Simple(true));
        assertThrows(InvalidUserCreateException.class, () -> validBase().toBuilder().type(null).build().validateNewUserV2Simple(true));
        assertThrows(InvalidUserCreateException.class, () -> validBase().toBuilder().roles(Set.of()).build().validateNewUserV2Simple(true));
        User otpMissing = validBase();
        otpMissing.setOtpValidationMandatory(true);
        otpMissing.setOtpReference(null);
        assertThrows(InvalidUserCreateException.class, () -> otpMissing.validateNewUserV2Simple(true));
        assertThrows(InvalidUserCreateException.class, () -> validBase().toBuilder().tenantId(null).build().validateNewUserV2Simple(true));
        assertDoesNotThrow(() -> validBase().validateNewUserV2Simple(true));
    }

    @Test
    void userHelpers_andToUser() {
        User u = validBase();
        u.setMobileValidationMandatory(false);
        assertFalse(u.isMobileNumberAbsent());
        u.setOtpValidationMandatory(false);
        assertFalse(u.isOtpReferenceAbsent());
        u.nullifySensitiveFields();
        assertNull(u.getUsername());
        assertNotNull(u.getRoles());

        User src = validBase().toBuilder().gender(Gender.FEMALE).bloodGroup(null).roles(null).build();
        User converted = new User().toUser(src);
        assertEquals(Gender.FEMALE, converted.getGender());
        assertTrue(converted.getRoles().isEmpty());

        User withRoles = validBase().toBuilder().id(1L).uuid("uuid-1")
                .loggedInUserId(1L).loggedInUserUuid("uuid-1").build();
        assertFalse(withRoles.isLoggedInUserDifferentFromUpdatedUser());
        withRoles.setLoggedInUserId(99L);
        assertTrue(withRoles.isLoggedInUserDifferentFromUpdatedUser());

        User expiry = validBase().toBuilder().passwordExpiryDate(new Date()).build();
        Date before = expiry.getPasswordExpiryDate();
        expiry.setDefaultPasswordExpiry(30);
        assertSame(before, expiry.getPasswordExpiryDate());
        expiry.setPasswordExpiryDate(null);
        expiry.setDefaultPasswordExpiry(10);
        assertNotNull(expiry.getPasswordExpiryDate());

        u.setRoleToCitizen();
        assertEquals(UserType.CITIZEN, u.getType());
        u.updatePassword("new");
        assertEquals("new", u.getPassword());
        assertNotNull(u.getOtpValidationRequest());

        User bothAddr = validBase().toBuilder()
                .correspondenceAddress(validAddress())
                .permanentAddress(Address.builder().type(AddressType.PERMANENT).address("a").city("c").pinCode("1").build()).build();
        assertEquals(2, bothAddr.getPermanentAndCorrespondenceAddresses().size());
        assertFalse(validBase().toBuilder().addresses(null).build().isAddressesInvalid());
        assertTrue(validBase().toBuilder().addresses(Set.of(Address.builder().city("x".repeat(301)).build())).build()
                .isAddressesInvalid());
        assertFalse(validBase().toBuilder().permanentAddress(null).build().isPermanentAddressInvalid());
        assertTrue(validBase().toBuilder()
                .permanentAddress(Address.builder().city("x".repeat(301)).build()).build().isPermanentAddressInvalid());
        assertTrue(validBase().toBuilder().roles(Set.of(Role.builder().code(null).build())).build().isRolesAbsent());

        User noRoles = validBase().toBuilder().roles(null).build();
        noRoles.addRolesItem(Role.builder().code("C").build());
        assertEquals(1, noRoles.getRoles().size());
    }
}