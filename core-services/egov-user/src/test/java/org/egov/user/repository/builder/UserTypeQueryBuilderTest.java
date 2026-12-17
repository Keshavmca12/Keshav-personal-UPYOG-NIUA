package org.egov.user.repository.builder;
import org.egov.user.domain.model.UserSearchCriteria;
import org.egov.user.domain.model.enums.UserType;
import org.junit.jupiter.api.Test;
import java.util.ArrayList;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
class UserTypeQueryBuilderTest {
  @Test void sql(){var b=new UserTypeQueryBuilder();var v=new ArrayList<>();
  assertFalse(b.getQuery(UserSearchCriteria.builder().build(),v).contains(" WHERE"));
  b.getQuery(UserSearchCriteria.builder().tenantId("pb").limit(5).offset(0).sort(List.of("name")).id(List.of(1L)).userName("u").name("n").emailId("e").active(true).type(UserType.CITIZEN).mobileNumber("9").uuid(List.of("u")).addressId("1").addressStatus("active").fuzzyLogic(true).build(),v);
  assertTrue(b.getQueryV2(UserSearchCriteria.builder().tenantId("pb").excludeAddressDetails(true).build(),new ArrayList<>()).contains("userdata"));
  assertTrue(b.getQueryUserRoleSearch(UserSearchCriteria.builder().tenantId("pb").roleCodes(List.of("CITIZEN")).build(),new ArrayList<>()).contains("role_code"));
  assertTrue(b.getInsertUserQuery().contains("insert"));
  assertTrue(b.getUpdateUserQuery().contains("update"));
  b.getQuery(UserSearchCriteria.builder().tenantId("pb").addressId("1").addressStatus("active").fuzzyLogic(true).build(),new ArrayList<>());}
}
