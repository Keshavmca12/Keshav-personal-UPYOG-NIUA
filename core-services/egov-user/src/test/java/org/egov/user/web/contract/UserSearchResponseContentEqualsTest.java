package org.egov.user.web.contract;

import org.egov.user.domain.model.Role;
import org.egov.user.domain.model.User;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class UserSearchResponseContentEqualsTest {

    @Test
    void constructor_mapsRolesAndAddresses() {
        User domain = User.builder().id(2L).uuid("u").username("u").name("N").mobileNumber("9")
                .roles(Set.of(Role.builder().code("C").name("Citizen").tenantId("pb").build()))
                .permanentAddress(org.egov.user.domain.model.Address.builder().address("a").city("c").pinCode("1").build())
                .correspondenceAddress(org.egov.user.domain.model.Address.builder().address("b").city("d").pinCode("2").build())
                .build();
        UserSearchResponseContent fromUser = new UserSearchResponseContent(domain);
        assertEquals("u", fromUser.getUserName());
        assertEquals("9", fromUser.getMobileNumber());
        assertFalse(fromUser.getRoles().isEmpty());

        UserSearchResponseContent content = new UserSearchResponseContent();
        content.setGender("MALE");
        content.setBloodGroup("O+");
        content.setActive(true);
        content.setPermanentAddress("a");
        content.setPermanentCity("c");
        content.setPermanentPinCode("1");
        content.setCorrespondenceAddress("b");
        content.setCorrespondenceCity("d");
        content.setCorrespondencePinCode("2");
        User roundTrip = content.toUser();
        assertNotNull(roundTrip.getPermanentAddress());
        assertNotNull(roundTrip.getCorrespondenceAddress());
    }
}