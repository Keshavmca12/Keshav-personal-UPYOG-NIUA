package org.egov.user.web.contract;

import org.egov.user.domain.model.Address;
import org.egov.user.domain.model.Role;
import org.egov.user.domain.model.User;
import org.egov.user.domain.model.enums.*;
import org.junit.jupiter.api.Test;

import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;

class UserRequestV2Test {
    @Test void roundTrip() {
        User domain = User.builder().username("u").name("n").gender(Gender.FEMALE)
                .bloodGroup(BloodGroup.A_POSITIVE).roles(Set.of(Role.builder().code("C").name("r").build())).build();
        UserRequestV2 c = new UserRequestV2(domain);
        assertThat(c.getGender()).isEqualTo("FEMALE");
        UserRequestV2 req = UserRequestV2.builder().name("n").userName("u").gender("Male").bloodGroup("O+")
                .type(UserType.CITIZEN).tenantId("t").roles(Set.of(RoleRequest.builder().code("CITIZEN").build()))
                .addresses(Set.of(Address.builder().city("c").address("a").pinCode("1").type(AddressType.PERMANENT).build()))
                .build();
        User mapped = req.toDomain(1L, "uuid", true);
        assertEquals(Gender.MALE, mapped.getGender());
        assertFalse(mapped.getActive());
    }

    @Test void optionalNullsAndUpdatePath() {
        UserRequestV2 fromDomain = new UserRequestV2(User.builder().username("u").build());
        assertNull(fromDomain.getGender());

        UserRequestV2 req = UserRequestV2.builder().userName("u").name("n").type(UserType.CITIZEN)
                .bloodGroup("O_POSITIVE").gender("FEMALE").active(true).accountLocked(true).build();
        User updated = req.toDomain(9L, "logged-in", false);
        assertTrue(updated.getActive());
        assertTrue(updated.getAccountLocked());
        assertEquals(BloodGroup.O_POSITIVE, updated.getBloodGroup());
        assertEquals("logged-in", updated.getLoggedInUserUuid());
    }

    @Test void builderAccessors() {
        UserRequestV2 r = UserRequestV2.builder().userName("u").name("n").tenantId("pb").gender("FEMALE")
                .bloodGroup("O_POSITIVE").type(UserType.CITIZEN).active(true).build();
        assertEquals("pb", r.getTenantId());
        assertNotNull(new UserRequestV2(User.builder().username("x").build()));
    }
}
