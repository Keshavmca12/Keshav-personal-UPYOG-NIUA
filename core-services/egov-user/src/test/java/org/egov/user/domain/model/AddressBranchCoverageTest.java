package org.egov.user.domain.model;

import org.egov.user.domain.model.enums.AddressType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AddressBranchCoverageTest {

    @Test
    void validationAndEqualityBranches() {
        Address a = Address.builder().id(1L).type(AddressType.PERMANENT).address("line").city("city").pinCode("123").build();
        Address sameId = Address.builder().id(1L).type(AddressType.CORRESPONDENCE).build();
        assertEquals(a, sameId);
        assertNotEquals(a, Address.builder().id(2L).build());

        assertFalse(a.isInvalid());
        assertTrue(Address.builder().pinCode("12345678901").build().isInvalid());
        assertTrue(Address.builder().city("x".repeat(301)).build().isInvalid());
        assertTrue(Address.builder().address("x".repeat(301)).build().isInvalid());

        assertTrue(Address.builder().city("c").build().isNotEmpty());
        assertFalse(Address.builder().build().isNotEmpty());

        assertFalse(a.isMandatoryFieldsMissing(false));
        assertTrue(Address.builder().city("").pinCode("1").address("a").build().isMandatoryFieldsMissing(true));
        assertTrue(Address.builder().city("c").pinCode("").address("a").build().isMandatoryFieldsMissing(true));
        assertTrue(Address.builder().city("c").pinCode("1").address("").build().isMandatoryFieldsMissing(true));
        assertFalse(a.isMandatoryFieldsMissing(true));
    }
}