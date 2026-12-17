package org.egov.user.domain.model;

import org.egov.user.domain.exception.InvalidUserCreateException;
import org.egov.user.domain.model.enums.UserType;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class UserExtendedCoverageTest {
    @Test void v2Validation() {
        User u = User.builder().username("u").name("n").mobileNumber("9").active(true).type(UserType.CITIZEN)
                .tenantId("t").roles(Set.of(Role.builder().code("C").build())).build();
        u.validateNewUserV2Simple(true);
        assertThrows(InvalidUserCreateException.class, () -> User.builder().username("u").build().validateNewUserV2(true));
    }

    @Test void helpers() {
        User u = new User();
        u.addAddressItem(Address.builder().city("c").build());
        u.addRolesItem(Role.builder().code("R").build());
        u.setRoles(null);
        assertNotNull(u.getRoles());
        assertNotNull(new User().toUser(User.builder().username("x").active(true).roles(null).build()).getRoles());
        assertEquals(1, User.builder().correspondenceAddress(Address.builder().city("c").build()).build()
                .getPermanentAndCorrespondenceAddresses().size());
    }

    @Test void v2ValidationPaths() {
        User invalid = User.builder().username("u").name("n").mobileNumber("9").active(true).type(UserType.CITIZEN)
                .tenantId("t").roles(Set.of(Role.builder().code("C").build()))
                .addresses(Set.of(Address.builder().city("x".repeat(301)).build())).build();
        assertThrows(InvalidUserCreateException.class, () -> invalid.validateNewUserV2(true));
        User src = User.builder().username("u").gender(org.egov.user.domain.model.enums.Gender.FEMALE).active(true)
                .roles(Set.of(Role.builder().code("R").name("n").build())).build();
        assertEquals(org.egov.user.domain.model.enums.Gender.FEMALE, new User().toUser(src).getGender());
    }
}
