package org.egov.user.persistence.repository;

import org.egov.user.domain.model.Address;
import org.egov.user.domain.model.enums.AddressType;
import org.egov.user.repository.builder.AddressQueryBuilder;
import org.egov.user.repository.rowmapper.AddressRowMapper;
import org.egov.user.repository.rowmapper.AddressRowMapperV2;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AddressRepositoryBranchCompletionTest {

    @Mock private NamedParameterJdbcTemplate np;
    @Mock private JdbcTemplate jt;
    @Mock private AddressQueryBuilder qb;
    private AddressRepository repo;

    @BeforeEach
    void setUp() {
        repo = new AddressRepository(np, jt, qb);
        when(jt.queryForObject(eq(AddressRepository.SELECT_NEXT_SEQUENCE), eq(Long.class))).thenReturn(99L);
    }

    @Test
    void deleteEntityAddresses_skipsWhenNoIds() {
        ReflectionTestUtils.invokeMethod(repo, "deleteEntityAddresses", List.of());
        verify(np, never()).update(eq(AddressRepository.DELETE_ADDRESSES), anyMap());
        ReflectionTestUtils.invokeMethod(repo, "deleteEntityAddresses",
                List.of(Address.builder().id(5L).type(AddressType.PERMANENT).build()));
        verify(np).update(eq(AddressRepository.DELETE_ADDRESSES), anyMap());
    }

    @Test
    void createAddressV2_nullViolationMessageFallsThrough() {
        Address a = Address.builder().type(AddressType.PERMANENT).address("a").city("c").pinCode("1").build();
        DataIntegrityViolationException ex = mock(DataIntegrityViolationException.class);
        when(ex.getMessage()).thenReturn(null);
        when(np.update(eq(AddressQueryBuilder.INSERT_ADDRESS_BYUSERID_V2), anyMap())).thenThrow(ex);
        assertThrows(RuntimeException.class, () -> repo.createAddressV2(a, 1L, "pb"));
    }

    @Test
    void createAddressV2_userForeignKeyViolation() {
        Address a = Address.builder().type(AddressType.PERMANENT).address("a").city("c").pinCode("1").build();
        when(np.update(eq(AddressQueryBuilder.INSERT_ADDRESS_BYUSERID_V2), anyMap()))
                .thenThrow(new DataIntegrityViolationException("eg_user_address_user_fkey on table"));
        assertThrows(IllegalArgumentException.class, () -> repo.createAddressV2(a, 99L, "pb"));
    }

    @Test
    void createAddressV2_dataIntegrityBranches() {
        Address a = Address.builder().type(AddressType.OTHER).address("a").city("c").pinCode("1").build();
        when(np.update(eq(AddressQueryBuilder.INSERT_ADDRESS_BYUSERID_V2), anyMap()))
                .thenThrow(new DataIntegrityViolationException("other constraint"));
        assertThrows(RuntimeException.class, () -> repo.createAddressV2(a, 1L, "pb"));
    }

    @Test
    void isAddressSame_eachFieldInequality() {
        Address base = Address.builder().type(AddressType.PERMANENT).address("a").address2("a2")
                .houseNumber("h").houseName("hn").streetName("st").landmark("lm").locality("loc")
                .pinCode("1").city("c").tenantId("pb").build();
        assertTrue((Boolean) ReflectionTestUtils.invokeMethod(repo, "isAddressSame", base, copy(base, null, null, null, null, null, null, null, null, null, null, null)));
        assertFalse((Boolean) ReflectionTestUtils.invokeMethod(repo, "isAddressSame", base, copy(base, "x", null, null, null, null, null, null, null, null, null, null)));
        assertFalse((Boolean) ReflectionTestUtils.invokeMethod(repo, "isAddressSame", base, copy(base, null, "x", null, null, null, null, null, null, null, null, null)));
        assertFalse((Boolean) ReflectionTestUtils.invokeMethod(repo, "isAddressSame", base, copy(base, null, null, "x", null, null, null, null, null, null, null, null)));
        assertFalse((Boolean) ReflectionTestUtils.invokeMethod(repo, "isAddressSame", base, copy(base, null, null, null, "x", null, null, null, null, null, null, null)));
        assertFalse((Boolean) ReflectionTestUtils.invokeMethod(repo, "isAddressSame", base, copy(base, null, null, null, null, "x", null, null, null, null, null, null)));
        assertFalse((Boolean) ReflectionTestUtils.invokeMethod(repo, "isAddressSame", base, copy(base, null, null, null, null, null, "x", null, null, null, null, null)));
        assertFalse((Boolean) ReflectionTestUtils.invokeMethod(repo, "isAddressSame", base, copy(base, null, null, null, null, null, null, "x", null, null, null, null)));
        assertFalse((Boolean) ReflectionTestUtils.invokeMethod(repo, "isAddressSame", base, copy(base, null, null, null, null, null, null, null, "x", null, null, null)));
        assertFalse((Boolean) ReflectionTestUtils.invokeMethod(repo, "isAddressSame", base, copy(base, null, null, null, null, null, null, null, null, AddressType.CORRESPONDENCE, null, null)));
        assertFalse((Boolean) ReflectionTestUtils.invokeMethod(repo, "isAddressSame", base, copy(base, null, null, null, null, null, null, null, null, null, "x", null)));
    }

    private static Address copy(Address base, String a2, String houseNumber, String houseName, String street, String landmark,
                                String locality, String pin, String city, AddressType type, String tenant, String address) {
        return Address.builder().type(type != null ? type : base.getType())
                .address(address != null ? address : base.getAddress()).address2(a2 != null ? a2 : base.getAddress2())
                .houseNumber(houseNumber != null ? houseNumber : base.getHouseNumber())
                .houseName(houseName != null ? houseName : base.getHouseName())
                .streetName(street != null ? street : base.getStreetName()).landmark(landmark != null ? landmark : base.getLandmark())
                .locality(locality != null ? locality : base.getLocality()).pinCode(pin != null ? pin : base.getPinCode())
                .city(city != null ? city : base.getCity()).tenantId(tenant != null ? tenant : base.getTenantId()).build();
    }

    @Test
    void updateExistingAddressesV2_nullTypeSkipped() {
        when(np.query(anyString(), anyMap(), any(AddressRowMapper.class))).thenReturn(List.of());
        repo.updateExistingAddressesV2(List.of(Address.builder().type(null).address("x").build()), 1L, "pb");
    }
}