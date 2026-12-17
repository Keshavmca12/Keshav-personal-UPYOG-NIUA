package org.egov.pg.repository;

import org.egov.pg.models.Transaction;
import org.egov.pg.web.models.TransactionCriteria;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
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
    public void fetchTransactionsDelegatesToJdbcTemplate() {
        TransactionCriteria criteria = TransactionCriteria.builder().txnId("TXN1").build();
        List<Transaction> expected = Collections.singletonList(Transaction.builder().txnId("TXN1").build());
        when(jdbcTemplate.query(anyString(), any(RowMapper.class), any(Object[].class))).thenReturn(expected);

        List<Transaction> result = repository.fetchTransactions(criteria);

        assertSame(expected, result);
        ArgumentCaptor<String> sqlCaptor = ArgumentCaptor.forClass(String.class);
        verify(jdbcTemplate).query(sqlCaptor.capture(), any(RowMapper.class), any(Object[].class));
        assertTrue(sqlCaptor.getValue().contains("pg.txn_id = ?"));
    }

    @Test
    public void fetchTransactionsByTimeRangeDelegatesToJdbcTemplate() {
        TransactionCriteria criteria = TransactionCriteria.builder().txnStatus(Transaction.TxnStatusEnum.PENDING).build();
        List<Transaction> expected = Collections.emptyList();
        when(jdbcTemplate.query(anyString(), any(RowMapper.class), any(Object[].class))).thenReturn(expected);

        List<Transaction> result = repository.fetchTransactionsByTimeRange(criteria, 1L, 2L);

        assertSame(expected, result);
    }
}