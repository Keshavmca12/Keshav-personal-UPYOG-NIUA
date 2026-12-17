package org.egov.user.domain.model;

import org.egov.user.domain.model.enums.*;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class UpdateRequestTest {
    @Test void maps() {
        User u = User.builder().username("u").name("n").gender(Gender.FEMALE).bloodGroup(BloodGroup.O_POSITIVE)
                .permanentAddress(Address.builder().address("a").city("c").pinCode("p").build())
                .roles(Set.of(Role.builder().code("CITIZEN").build())).build();
        UpdateRequest r = new UpdateRequest(u);
        assertEquals("a", r.getPermanentAddress());
        assertEquals(Gender.FEMALE, r.toDomain(1L, true).getGender());
    }
}
