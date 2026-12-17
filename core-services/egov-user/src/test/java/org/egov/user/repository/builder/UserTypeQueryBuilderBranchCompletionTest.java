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
    }
}