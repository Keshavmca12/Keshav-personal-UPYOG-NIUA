package org.egov.user.web.contract;

import org.egov.user.domain.model.Address;
import org.egov.user.domain.model.Role;
import org.egov.user.domain.model.User;
import org.egov.user.domain.model.enums.*;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class UserSearchResponseContentTest {
    @Test void mapsUser() {
        User u = User.builder().username("u").gender(Gender.FEMALE).bloodGroup(BloodGroup.A_POSITIVE)
                .permanentAddress(Address.builder().address("a").city("c").pinCode("p").build())
                .roles(Set.of(Role.builder().code("CITIZEN").build())).build();
        UserSearchResponseContent c = new UserSearchResponseContent(u);
        assertEquals("a", c.getPermanentAddress());
        assertEquals(Gender.FEMALE, c.toUser().getGender());
    }

    @Test void invalidGender() {
        UserSearchResponseContent c = new UserSearchResponseContent();
        c.setGender("bad");
        assertThrows(RuntimeException.class, c::toUser);
    }
}
