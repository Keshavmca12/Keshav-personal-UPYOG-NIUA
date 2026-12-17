package org.egov.user.repository.builder;

import org.egov.user.domain.model.UserSearchCriteria;
import org.egov.user.domain.model.enums.UserType;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class UserTypeQueryBuilderBranchCompletionTest {

    @Test
    void addWhereClause_individualFieldBranches() {
        UserTypeQueryBuilder qb = new UserTypeQueryBuilder();
        List<Object> values = new ArrayList<>();

        qb.getQuery(UserSearchCriteria.builder().id(List.of(1L)).build(), values);
        values.clear();
        qb.getQuery(UserSearchCriteria.builder().uuid(List.of("u1")).build(), values);
        values.clear();
        qb.getQuery(UserSearchCriteria.builder().active(false).build(), values);
        values.clear();
        qb.getQuery(UserSearchCriteria.builder().tenantId("ap").type(UserType.EMPLOYEE).build(), values);
        values.clear();
        qb.getQuery(UserSearchCriteria.builder().sort(List.of()).tenantId("ap").build(), values);
        values.clear();
        String noPaging = qb.getQuery(UserSearchCriteria.builder().tenantId("ap").limit(0).build(), values);
        assertFalse(noPaging.contains("LIMIT"));

        values.clear();
        qb.getQueryUserRoleSearch(UserSearchCriteria.builder().tenantId(null).roleCodes(List.of("R")).build(), values);

        values.clear();
        assertFalse(qb.getQuery(UserSearchCriteria.builder().build(), values).contains("WHERE"));

        values.clear();
        String v2NoAddr = qb.getQueryV2(UserSearchCriteria.builder().tenantId("ap").excludeAddressDetails(true).build(), values);
        assertTrue(v2NoAddr.contains("userdata"));
        values.clear();
        qb.getQueryV2(UserSearchCriteria.builder().tenantId("ap").excludeAddressDetails(false).addressId("a1").build(), values);
        values.clear();
        qb.getQueryV2(UserSearchCriteria.builder().tenantId("ap").excludeAddressDetails(true).addressId("aid").build(), values);
        values.clear();
        qb.getQuery(UserSearchCriteria.builder().userName("u").build(), values);
        values.clear();
        qb.getQuery(UserSearchCriteria.builder().id(List.of()).tenantId("ap").build(), values);
        values.clear();
        qb.getQuery(UserSearchCriteria.builder().type(UserType.CITIZEN).build(), values);
    }
}