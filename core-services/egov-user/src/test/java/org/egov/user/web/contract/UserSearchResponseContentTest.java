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
        User u = User.builder().username("u").gender(Gender.FEMALE).active(true)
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

    @Test void toUser_mapsAddressesBloodAndRoles() {
        UserSearchResponseContent c = new UserSearchResponseContent();
        c.setGender("MALE");
        c.setActive(true);
        c.setBloodGroup("O_POSITIVE");
        c.setPermanentAddress("pa");
        c.setPermanentCity("pc");
        c.setPermanentPinCode("pp");
        c.setCorrespondenceAddress("ca");
        c.setRoles(Set.of(RoleRequest.builder().code("ADMIN").name("Admin").build()));
        User user = c.toUser();
        assertEquals(Gender.MALE, user.getGender());
        assertEquals(BloodGroup.O_POSITIVE, user.getBloodGroup());
        assertNotNull(user.getPermanentAddress());
        assertNotNull(user.getCorrespondenceAddress());
        assertEquals(1, user.getRoles().size());
    }

    @Test void invalidBloodGroupThrows() {
        UserSearchResponseContent c = new UserSearchResponseContent();
        c.setBloodGroup("not-valid");
        assertThrows(RuntimeException.class, c::toUser);
    }

    @Test void constructorMapsCorrespondence() {
        User u = User.builder().username("u").digilockerid("dl")
                .correspondenceAddress(Address.builder().address("ca").city("cc").pinCode("cp").build())
                .roles(Set.of(Role.builder().code("CITIZEN").name("C").build())).gender(Gender.MALE).build();
        UserSearchResponseContent c = new UserSearchResponseContent(u);
        assertEquals("ca", c.getCorrespondenceAddress());
        assertEquals("dl", c.getDigilockerid());
    }
}