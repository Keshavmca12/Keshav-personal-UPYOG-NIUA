package org.egov.pg.repository;

import org.egov.pg.models.Transaction;
import org.egov.pg.web.models.TransactionCriteria;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@RunWith(MockitoJUnitRunner.class)
public class TransactionRepositoryTest {

    @Mock
    private JdbcTemplate jdbcTemplate;

    private TransactionRepository repository;

    @Before
    public void setUp() {
        repository = new TransactionRepository(jdbcTemplate);
    }

    @Test
    public void fetchTransactionsRunsJdbcQuery() {
        TransactionCriteria criteria = TransactionCriteria.builder().tenantId("pb").build();
        when(jdbcTemplate.query(anyString(), any(RowMapper.class), any(Object[].class)))
                .thenReturn(Collections.emptyList());

        List<Transaction> result = repository.fetchTransactions(criteria);

        assertEquals(0, result.size());
        verify(jdbcTemplate).query(anyString(), any(RowMapper.class), any(Object[].class));
    }

    @Test
    public void fetchTransactionsByTimeRangeRunsJdbcQuery() {
        TransactionCriteria criteria = TransactionCriteria.builder().tenantId("pb").build();
        Transaction txn = Transaction.builder().tenantId("pb").build();
        when(jdbcTemplate.query(anyString(), any(RowMapper.class), any(Object[].class)))
                .thenReturn(Collections.singletonList(txn));

        List<Transaction> result = repository.fetchTransactionsByTimeRange(criteria, 1L, 2L);

        assertEquals(1, result.size());
        verify(jdbcTemplate).query(anyString(), any(RowMapper.class), any(Object[].class));
    }
}