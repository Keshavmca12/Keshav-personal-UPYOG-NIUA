package org.egov.pg.repository;

import org.egov.pg.models.Transaction;
import org.egov.pg.web.models.TransactionCriteria;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class TransactionQueryBuilderTest {

    @Test
    public void buildQueryWithCriteriaAndPagination() {
        TransactionCriteria criteria = TransactionCriteria.builder()
                .tenantId("pb")
                .txnId("TXN1")
                .txnStatus(Transaction.TxnStatusEnum.PENDING)
                .limit(10)
                .offset(5)
                .build();
        List<Object> params = new ArrayList<>();

        String query = TransactionQueryBuilder.getPaymentSearchQueryByCreatedTimeRange(criteria, params);

        assertTrue(query.contains("WHERE"));
        assertTrue(query.contains("pg.tenant_id = ?"));
        assertTrue(query.contains("order by pg.created_time desc"));
        assertTrue(query.contains("limit ?"));
        assertTrue(query.contains("offset ?"));
        assertEquals(5, params.size());
    }

    @Test
    public void buildQueryWithTimeRangeAddsCreatedTimePredicates() {
        TransactionCriteria criteria = TransactionCriteria.builder().tenantId("pb").build();
        List<Object> params = new ArrayList<>();

        String query = TransactionQueryBuilder.getPaymentSearchQueryByCreatedTimeRange(criteria, 1000L, 2000L, params);

        assertTrue(query.contains("pg.created_time >= ?"));
        assertTrue(query.contains("pg.created_time <= ?"));
        assertEquals(3, params.size());
        assertEquals("pb", params.get(0));
        assertEquals(1000L, params.get(1));
        assertEquals(2000L, params.get(2));
    }

    @Test
    public void buildTimeRangeQueryAppendsAndWhenWherePresentTest() {
        TransactionCriteria criteria = TransactionCriteria.builder()
                .tenantId("pb")
                .userUuid("u1")
                .billId("b1")
                .consumerCode("c1")
                .receipt("r1")
                .build();
        List<Object> params = new ArrayList<>();

        String query = TransactionQueryBuilder.getPaymentSearchQueryByCreatedTimeRange(criteria, 1000L, 2000L, params);

        assertTrue(query.contains(" AND "));
        assertTrue(query.contains("pg.created_time >= ?"));
        assertEquals(7, params.size());
    }

    @Test
    public void buildQueryWithOffsetOnlyWhenLimitZeroTest() {
        TransactionCriteria criteria = TransactionCriteria.builder()
                .tenantId("pb")
                .limit(0)
                .offset(3)
                .build();
        List<Object> params = new ArrayList<>();

        String query = TransactionQueryBuilder.getPaymentSearchQueryByCreatedTimeRange(criteria, params);

        assertTrue(query.contains("offset ?"));
        assertEquals(2, params.size());
    }

    @Test
    public void buildQueryWithoutCriteriaOmitsWhereClause() {
        TransactionCriteria criteria = new TransactionCriteria();
        List<Object> params = new ArrayList<>();

        String query = TransactionQueryBuilder.getPaymentSearchQueryByCreatedTimeRange(criteria, params);

        assertTrue(!query.contains(" WHERE "));
        assertTrue(query.contains("order by pg.created_time desc"));
    }
}