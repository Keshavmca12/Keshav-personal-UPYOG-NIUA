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
}
