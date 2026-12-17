package org.egov.user.repository.builder;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class RoleQueryBuilderTest {
  @Test void constants(){assertTrue(RoleQueryBuilder.INSERT_USER_ROLES.contains("eg_userrole_v1"));assertNotNull(new RoleQueryBuilder());}
}
