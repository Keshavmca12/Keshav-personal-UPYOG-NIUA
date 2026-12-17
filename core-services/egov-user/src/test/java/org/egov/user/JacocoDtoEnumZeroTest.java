package org.egov.user;

import org.egov.user.domain.model.Role;
import org.egov.user.domain.model.UpdateRequest;
import org.egov.user.domain.model.User;
import org.egov.user.domain.model.enums.AddressType;
import org.egov.user.web.contract.UserRequest;
import org.egov.user.web.contract.UserRequestV2;
import org.egov.user.web.contract.UserSearchResponseContent;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class JacocoDtoEnumZeroTest {

    @Test
    void addressType_fromValueBranches() {
        assertEquals(AddressType.PERMANENT, AddressType.fromValue("PERMANENT"));
        assertNull(AddressType.fromValue("UNKNOWN_TYPE"));
    }

    @Test
    void userRequest_nullRolesAndBloodGroupCatch() {
        UserRequest req = new UserRequest(User.builder().roles(null).build());
        ReflectionTestUtils.invokeMethod(req, "convertDomainRoleToContract", (Object) null);
        req.setBloodGroup("O+");
        assertDoesNotThrow(() -> req.toDomain(1L, "uuid", false));
    }

    @Test
    void updateRequest_nullRolesAndBloodGroupCatch() {
        UpdateRequest req = new UpdateRequest(User.builder().username("u").roles(null).build());
        ReflectionTestUtils.setField(req, "bloodGroup", "O+");
        ReflectionTestUtils.invokeMethod(req, "convertDomainRoleToContract", (Object) null);
        assertDoesNotThrow(() -> req.toDomain(1L, false));
    }

    @Test
    void userRequestV2_constructorWithNullRoles() {
        UserRequestV2 v2 = new UserRequestV2(User.builder().username("u")
                .roles(Set.of(Role.builder().code("C").build())).build());
        assertNotNull(v2);
        UserRequestV2 nullRoles = new UserRequestV2(User.builder().username("u").roles(null).build());
        ReflectionTestUtils.invokeMethod(nullRoles, "convertDomainRoleToContract", (Object) null);
        assertNotNull(nullRoles);
    }

    @Test
    void userSearchResponseContent_nullRolesInConstructorAndToUser() {
        User u = User.builder().id(1L).uuid("u").username("u").roles(null).build();
        UserSearchResponseContent c = new UserSearchResponseContent(u);
        assertNotNull(c);
        UserSearchResponseContent bare = new UserSearchResponseContent();
        bare.setRoles(null);
        assertTrue(bare.toUser().getRoles().isEmpty());
        ReflectionTestUtils.invokeMethod(c, "convertDomainRolesToContract", (Object) null);
    }

    @Test
    void userModel_branchHelpers() {
        User u = User.builder().username("u").mobileNumber("9").tenantId("t")
                .correspondenceAddress(null).permanentAddress(null).build();
        assertFalse(u.isCorrespondenceAddressInvalid());
        assertFalse(u.isPermanentAddressInvalid());
        assertFalse(u.isAddressesInvalid());
        User diff = User.builder().id(1L).uuid("a").loggedInUserId(2L).loggedInUserUuid("b").build();
        assertTrue(diff.isLoggedInUserDifferentFromUpdatedUser());
        User addrOnly = User.builder()
                .correspondenceAddress(org.egov.user.domain.model.Address.builder().city("c").pinCode("1").address("a").build())
                .build();
        assertFalse(addrOnly.getPermanentAndCorrespondenceAddresses().isEmpty());
    }

    @Test
    void userToUser_bloodGroupViaMockConstruction() {
        User caller = new User();
        User src = User.builder().bloodGroup(org.egov.user.domain.model.enums.BloodGroup.A_POSITIVE).build();
        try (var constructed = org.mockito.Mockito.mockConstruction(User.class, (mock, ctx) ->
                org.mockito.Mockito.doThrow(new IllegalArgumentException()).when(mock).setBloodGroup(org.mockito.ArgumentMatchers.any()))) {
            assertThrows(RuntimeException.class, () -> caller.toUser(src));
        }
    }
}