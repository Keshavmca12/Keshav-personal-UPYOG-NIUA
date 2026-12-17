package org.egov.user.persistence.repository;
import org.egov.user.domain.model.Address;
import org.egov.user.domain.model.AddressSearchCriteria;
import org.egov.user.domain.model.enums.AddressType;
import org.egov.user.domain.service.utils.UserConstants;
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
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import java.util.Collections;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness=Strictness.LENIENT)
class AddressRepositoryUnitTest {
  @Mock NamedParameterJdbcTemplate np; @Mock JdbcTemplate jt; @Mock AddressQueryBuilder qb; AddressRepository repo;
  @BeforeEach void setUp(){repo=new AddressRepository(np,jt,qb);when(jt.queryForObject(eq(AddressRepository.SELECT_NEXT_SEQUENCE),eq(Long.class))).thenReturn(100L);} 
  @Test void paths(){Address a=Address.builder().type(AddressType.PERMANENT).address("a").city("c").pinCode("1").build();repo.create(a,1L,"pb");
  Address ex=Address.builder().id(1L).type(AddressType.PERMANENT).addressType("PERMANENT").tenantId("pb").address("o").city("c").pinCode("1").build();
  Address ex2=Address.builder().id(2L).type(AddressType.CORRESPONDENCE).addressType("CORRESPONDENCE").tenantId("pb").build();
  when(np.query(anyString(),anyMap(),any(AddressRowMapper.class))).thenReturn(List.of(ex,ex2),List.of(ex));
  assertThrows(NullPointerException.class,()->repo.update(null,1L,"pb"));
  repo.update(List.of(Address.builder().type(AddressType.PERMANENT).addressType("PERMANENT").address("n").city("c").pinCode("2").build(),Address.builder().type(AddressType.OTHER).addressType("OTHER").address("b").city("c").pinCode("3").build()),9L,"pb");
  when(np.update(eq(AddressQueryBuilder.INSERT_ADDRESS_BYUSERID_V2),anyMap())).thenReturn(1);assertEquals(100L,repo.createAddressV2(a,1L,"pb").getId());
  when(np.update(eq(AddressQueryBuilder.INSERT_ADDRESS_BYUSERID_V2),anyMap())).thenThrow(new DuplicateKeyException("d"));assertThrows(DuplicateKeyException.class,()->repo.createAddressV2(a,1L,"pb"));
  when(np.update(eq(AddressQueryBuilder.INSERT_ADDRESS_BYUSERID_V2),anyMap())).thenThrow(new DataIntegrityViolationException("eg_user_address_user_fkey"));assertThrows(IllegalArgumentException.class,()->repo.createAddressV2(a,1L,"pb"));
  when(np.update(eq(AddressQueryBuilder.INSERT_ADDRESS_BYUSERID_V2),anyMap())).thenThrow(new DataIntegrityViolationException("x"));assertThrows(RuntimeException.class,()->repo.createAddressV2(a,1L,"pb"));
  when(np.update(eq(AddressQueryBuilder.INSERT_ADDRESS_BYUSERID_V2),anyMap())).thenReturn(1);
  when(np.update(anyString(),anyMap())).thenReturn(1);
  repo.updateAddressV2(1L,1L,UserConstants.ADDRESS_INACTIVE_STATUS);when(qb.getAddressQuery(any(),any())).thenReturn("q");when(jt.query(anyString(),any(Object[].class),any(AddressRowMapperV2.class))).thenReturn(List.of());
  repo.getAddressV2(AddressSearchCriteria.builder().tenantId("pb").build());  repo.updateExistingAddressesV2(List.of(Address.builder().type(AddressType.PERMANENT).addressType("PERMANENT").address("n").city("c").pinCode("1").tenantId("pb").build()),1L,"pb");repo.updateExistingAddressesV2(null,1L,"pb");}
  @Test void v2SyncAndDeleteBranches(){Address permanent=Address.builder().id(1L).type(AddressType.PERMANENT).addressType("PERMANENT").tenantId("pb").address("old").city("c").pinCode("1").build();
  when(np.query(anyString(),anyMap(),any(AddressRowMapper.class))).thenReturn(List.of(permanent));
  assertThrows(NullPointerException.class,()->repo.update(null,1L,"pb"));verify(np).update(eq(AddressRepository.DELETE_ADDRESSES),anyMap());
  when(np.update(eq(AddressQueryBuilder.INSERT_ADDRESS_BYUSERID_V2),anyMap())).thenReturn(1);
  repo.updateExistingAddressesV2(List.of(Address.builder().type(AddressType.PERMANENT).address("new").city("c").pinCode("1").build()),1L,"pb");
  repo.updateExistingAddressesV2(List.of(Address.builder().type(AddressType.CORRESPONDENCE).address("c").city("c").pinCode("2").build()),1L,"pb");}

  @Test
  void isAddressSame_allFieldBranches() {
    Address db = Address.builder().id(5L).type(AddressType.PERMANENT).addressType("PERMANENT").tenantId("pb")
            .address("old").address2("a2").houseNumber("h").houseName("hn").streetName("st")
            .landmark("lm").locality("loc").city("c").pinCode("1").build();
    when(np.query(anyString(), anyMap(), any(AddressRowMapper.class))).thenReturn(List.of(db));
  when(np.update(eq(AddressQueryBuilder.INSERT_ADDRESS_BYUSERID_V2), anyMap())).thenReturn(1);
  when(np.update(anyString(), anyMap())).thenReturn(1);

  Address unchanged = Address.builder().type(AddressType.PERMANENT).address("old").address2("a2").houseNumber("h")
            .houseName("hn").streetName("st").landmark("lm").locality("loc").city("c").pinCode("1").tenantId("pb").build();
  repo.updateExistingAddressesV2(List.of(unchanged), 1L, "pb");

  Address changed = Address.builder().type(AddressType.PERMANENT).address("new").address2("a2").houseNumber("h")
            .houseName("hn").streetName("st").landmark("lm").locality("loc").city("c").pinCode("1").tenantId("pb").build();
  repo.updateExistingAddressesV2(List.of(changed), 1L, "pb");

  repo.updateExistingAddressesV2(List.of(Address.builder().type(null).address("x").build()), 1L, "pb");
  repo.updateExistingAddressesV2(List.of(Address.builder().type(AddressType.OTHER).address("b").city("c").pinCode("3").build()), 1L, "pb");

  assertFalse((Boolean) org.springframework.test.util.ReflectionTestUtils.invokeMethod(repo, "isAddressSame", (Address) null, db));
  assertFalse((Boolean) org.springframework.test.util.ReflectionTestUtils.invokeMethod(repo, "isAddressSame", changed, (Address) null));
  }

  @Test
  void updateEarlyReturnDeleteBranchesAndGenericCreateError() {
    when(np.query(anyString(), anyMap(), any(AddressRowMapper.class))).thenReturn(Collections.emptyList());
    repo.update(Collections.emptyList(), 1L, "pb");
    when(np.update(anyString(), anyMap())).thenReturn(1);
    Address a = Address.builder().type(AddressType.PERMANENT).address("a").city("c").pinCode("1").build();
    when(np.update(eq(AddressQueryBuilder.INSERT_ADDRESS_BYUSERID_V2), anyMap()))
        .thenThrow(new org.springframework.jdbc.UncategorizedSQLException("task", "sql", new java.sql.SQLException("boom")));
    assertThrows(RuntimeException.class, () -> repo.createAddressV2(a, 1L, "pb"));
  }
}
