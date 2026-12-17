package org.egov.user.repository.rowmapper;

import org.egov.user.domain.model.Address;
import org.egov.user.domain.model.enums.AddressType;
import org.junit.jupiter.api.Test;

import java.sql.ResultSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AddressRowMapperTest {

    private final AddressRowMapper mapper = new AddressRowMapper();

    @Test
    void mapRow_mapsAddressAndType() throws Exception {
        ResultSet rs = mock(ResultSet.class);
        when(rs.getLong("id")).thenReturn(10L);
        when(rs.getString("type")).thenReturn("PERMANENT");
        when(rs.getString("address")).thenReturn("line1");
        when(rs.getString("city")).thenReturn("city");
        when(rs.getString("pincode")).thenReturn("110001");
        when(rs.getLong("userid")).thenReturn(5L);
        when(rs.getString("tenantid")).thenReturn("pg");

        Address address = mapper.mapRow(rs, 0);

        assertEquals(10L, address.getId());
        assertEquals(AddressType.PERMANENT, address.getType());
        assertEquals("line1", address.getAddress());
        assertEquals("city", address.getCity());
        assertEquals("110001", address.getPinCode());
        assertEquals(5L, address.getUserId());
        assertEquals("pg", address.getTenantId());
    }
}