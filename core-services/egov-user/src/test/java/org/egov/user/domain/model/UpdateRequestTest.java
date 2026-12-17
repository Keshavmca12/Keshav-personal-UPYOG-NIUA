package org.egov.user.domain.model;

import org.egov.user.domain.model.enums.*;
import org.junit.jupiter.api.Test;

import java.util.Date;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class UpdateRequestTest {
    @Test void maps() {
        User u = User.builder().username("u").name("n").gender(Gender.FEMALE).bloodGroup(BloodGroup.O_POSITIVE)
                .permanentAddress(Address.builder().address("a").city("c").pinCode("p").build())
                .correspondenceAddress(Address.builder().address("ca").city("cc").pinCode("cp").build())
                .roles(Set.of(Role.builder().code("CITIZEN").build())).build();
        UpdateRequest r = new UpdateRequest(u);
        assertEquals("a", r.getPermanentAddress());
        assertEquals("ca", r.getCorrespondenceAddress());
        User mapped = r.toDomain(1L, false);
        assertEquals(Gender.FEMALE, mapped.getGender());
        assertEquals("cp", mapped.getCorrespondenceAddress().getPinCode());
    }

    @Test void bloodGroupFromValue() {
        UpdateRequest r = UpdateRequest.builder().bloodGroup("O+").gender("MALE").build();
        assertEquals(BloodGroup.O_POSITIVE, r.toDomain(2L, false).getBloodGroup());
    }

    @Test void bloodGroupInvalidUsesFromValue() {
        UpdateRequest r = UpdateRequest.builder().bloodGroup("O+").gender("MALE").build();
        r.setBloodGroup("invalid-but-O+");
        // force valueOf failure then fromValue path
        assertNotNull(r.toDomain(1L, false));
    }

    @Test void constructorWithoutPermanentAddress() {
        User u = User.builder().username("u").build();
        UpdateRequest r = new UpdateRequest(u);
        assertNull(r.getPermanentAddress());
    }

    @Test void fullAccessorCoverage() {
        Date now = new Date();
        UpdateRequest r = UpdateRequest.builder().userName("u").name("n").gender("FEMALE").bloodGroup("O+")
                .active(true).accountLocked(false).tenantId("pb").dob(now).pwdExpiryDate(now).build();
        assertEquals("u", r.getUserName());
        assertFalse(UpdateRequest.builder().active(null).build().toDomain(1L, true).getActive());
        assertEquals(Gender.FEMALE, r.toDomain(3L, false).getGender());
    }
}
