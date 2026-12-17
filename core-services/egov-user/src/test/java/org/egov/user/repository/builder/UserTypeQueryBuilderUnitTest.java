package org.egov.user.repository.builder;

import org.egov.user.domain.model.UserSearchCriteria;
import org.egov.user.domain.model.enums.UserType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class UserTypeQueryBuilderUnitTest {

    private UserTypeQueryBuilder queryBuilder;

    @BeforeEach
    void setUp() {
        queryBuilder = new UserTypeQueryBuilder();
    }

    @Test
    void getQuery_emptyCriteria_returnsBaseWithoutWhere() {
        List<Object> values = new ArrayList<>();
        String sql = queryBuilder.getQuery(UserSearchCriteria.builder().build(), values);
        assertFalse(sql.contains(" WHERE"));
        assertTrue(values.isEmpty());
    }

    @Test
    void getQuery_tenantAndUserName_addsWhereClause() {
        List<Object> values = new ArrayList<>();
        queryBuilder.getQuery(UserSearchCriteria.builder().tenantId(" ap.public ").userName("  user1 ").build(), values);
        assertEquals(List.of("ap.public", "user1"), values);
    }

    @Test
    void getQuery_withLimitAndOffset_addsPagingWrapper() {
        List<Object> values = new ArrayList<>();
        queryBuilder.getQuery(UserSearchCriteria.builder().tenantId("ap").limit(10).offset(5).build(), values);
        assertEquals(3, values.size());
        assertEquals(15, values.get(2));
    }

    @Test
    void getQueryV2_excludeAddressUsesNoAddressSelect() {
        List<Object> values = new ArrayList<>();
        String sql = queryBuilder.getQueryV2(UserSearchCriteria.builder().tenantId("ap").excludeAddressDetails(true).build(), values);
        assertFalse(sql.contains("addr.address2"));
    }

    @Test
    void getQueryUserRoleSearch_buildsTenantAndRoleFilters() {
        List<Object> values = new ArrayList<>();
        String sql = queryBuilder.getQueryUserRoleSearch(UserSearchCriteria.builder().tenantId(" ap ").roleCodes(Arrays.asList("ADMIN", "CITIZEN")).build(), values);
        assertTrue(sql.contains("ur.role_code IN"));
        assertEquals(3, values.size());
    }

    @Test
    void sqlAccessorMethods_returnExpectedFragments() {
        assertTrue(queryBuilder.getInsertUserQuery().contains("insert into eg_user"));
        assertTrue(queryBuilder.getUserIdByUuid().contains("uuid"));
        assertTrue(queryBuilder.getDigilockerUpdateQuery().contains("digilockerid"));
        assertTrue(queryBuilder.getUserPresentByUserNameAndTenant().contains("count"));
        assertTrue(queryBuilder.getUpdateUserQuery().contains("update eg_user"));
    }

    @Test
    void getQuery_customSort_usesRequestedColumn() {
        List<Object> values = new ArrayList<>();
        String sql = queryBuilder.getQuery(UserSearchCriteria.builder().tenantId("ap").sort(Collections.singletonList("username")).build(), values);
        assertTrue(sql.contains("ORDER BY  userdata.username"));
    }

    @Test
    void getQuery_extendedFilters() {
        List<Object> values = new ArrayList<>();
        String sql = queryBuilder.getQuery(UserSearchCriteria.builder().tenantId("ap").id(Arrays.asList(1L, 2L)).uuid(Arrays.asList("u1")).type(UserType.CITIZEN).active(true).addressId("5").addressStatus("active").build(), values);
        assertTrue(sql.contains("userdata.id IN"));
        assertTrue(sql.contains("addr.status = ?"));
    }

    @Test
    void getQueryV2_andRoleSearch_sortPagingBranches() {
        List<Object> values = new ArrayList<>();
        String v2 = queryBuilder.getQueryV2(UserSearchCriteria.builder().tenantId("ap").name("n").emailId("e@x.com")
                .mobileNumber("9").userName("u").alternatemobilenumber("8").sort(List.of("name")).build(), values);
        assertTrue(v2.contains("WHERE"));
        values.clear();
        assertDoesNotThrow(() -> queryBuilder.getQueryUserRoleSearch(
                UserSearchCriteria.builder().roleCodes(List.of("R")).build(), values));
    }
}
