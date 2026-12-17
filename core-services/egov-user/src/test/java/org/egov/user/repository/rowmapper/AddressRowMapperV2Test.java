package org.egov.user.repository.rowmapper;

import org.egov.user.domain.model.Address;
import org.egov.user.domain.model.enums.AddressType;
import org.junit.jupiter.api.Test;

import java.sql.ResultSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AddressRowMapperV2Test {

    private final AddressRowMapperV2 mapper = new AddressRowMapperV2();

    @Test
    void mapRow_mapsExtendedAddressFields() throws Exception {
        ResultSet rs = mock(ResultSet.class);
        when(rs.getLong("id")).thenReturn(11L);
        when(rs.getString("type")).thenReturn("CORRESPONDENCE");
        when(rs.getString("address")).thenReturn("line1");
        when(rs.getString("city")).thenReturn("city");
        when(rs.getString("pincode")).thenReturn("110002");
        when(rs.getLong("userid")).thenReturn(6L);
        when(rs.getString("tenantid")).thenReturn("pg");
        when(rs.getString("address2")).thenReturn("line2");
        when(rs.getString("houseNumber")).thenReturn("12");
        when(rs.getString("houseName")).thenReturn("Home");
        when(rs.getString("streetName")).thenReturn("Street");
        when(rs.getString("landmark")).thenReturn("Landmark");
        when(rs.getString("locality")).thenReturn("Locality");

        Address address = mapper.mapRow(rs, 0);

        assertEquals(AddressType.CORRESPONDENCE, address.getType());
        assertEquals("line2", address.getAddress2());
        assertEquals("12", address.getHouseNumber());
        assertEquals("Home", address.getHouseName());
        assertEquals("Street", address.getStreetName());
        assertEquals("Landmark", address.getLandmark());
        assertEquals("Locality", address.getLocality());
    }
}