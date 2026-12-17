package org.egov.user.repository.builder;
import org.egov.user.domain.model.AddressSearchCriteria;
import org.egov.user.domain.model.enums.AddressType;
import org.junit.jupiter.api.Test;
import java.util.ArrayList;
import static org.junit.jupiter.api.Assertions.*;
class AddressQueryBuilderTest {
  @Test void query(){var b=new AddressQueryBuilder();var v=new ArrayList<>();
  var c=AddressSearchCriteria.builder().userUuid("u").userId(1L).tenantId("pb").addressType(AddressType.PERMANENT).city("c").pinCode("1").id(2L).status("active").build();
  assertTrue(b.getAddressQuery(c,v).contains("uadd.tenantid = ?"));assertEquals(8,v.size());
  assertTrue(b.getAddressQuery(AddressSearchCriteria.builder().tenantId("pb").userId(1L).build(),new ArrayList<>()).contains("AND"));
  assertFalse(b.getAddressQuery(AddressSearchCriteria.builder().build(), new ArrayList<>()).contains(" WHERE "));}
}
