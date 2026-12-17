package org.upyog.family.persistence.repository;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;
import org.upyog.family.persistence.builder.StateFamilySyncQueryBuilder;
import org.upyog.family.web.contract.state.StateFamily;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link StateFamilySyncRepositoryImpl} cache and DB layers.
 */
@ExtendWith(MockitoExtension.class)
class StateFamilySyncRepositoryImplTest {

    @Mock
    private JdbcTemplate jdbcTemplate;

    private ObjectMapper objectMapper;
    private StateFamilySyncRepositoryImpl repository;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        repository = new StateFamilySyncRepositoryImpl(
                jdbcTemplate, objectMapper, new StateFamilySyncQueryBuilder());
    }

    @Test
    @DisplayName("save populates cache and persists to database")
    void save_CacheAndDb() throws Exception {
        StateFamily stateFamily = StateFamily.builder()
                .stateCode("PG")
                .stateFamilyId("SF-100")
                .tenantId("pg.citya")
                .familyName("Kumar Family")
                .build();

        repository.save("ref-100", stateFamily);

        assertEquals(stateFamily, repository.findByReferenceId("ref-100"));
        assertEquals(stateFamily, repository.findByStateFamilyId("SF-100"));
        verify(jdbcTemplate).update(eq(StateFamilySyncQueryBuilder.INSERT_SYNC_SQL), any(), any(), any(), any(), any(), any(), any(), any(), any());
    }

    @Test
    @DisplayName("save keeps cache when database insert fails")
    void save_DbFailure_CacheIntact() {
        doThrow(new RuntimeException("db error")).when(jdbcTemplate)
                .update(eq(StateFamilySyncQueryBuilder.INSERT_SYNC_SQL), any(), any(), any(), any(), any(), any(), any(), any(), any());

        StateFamily stateFamily = StateFamily.builder()
                .stateFamilyId("SF-ERR")
                .tenantId("pg.citya")
                .build();
        repository.save("ref-err", stateFamily);

        assertEquals(stateFamily, repository.findByReferenceId("ref-err"));
    }

    @Test
    @DisplayName("findByReferenceId loads from DB on cache miss and re-populates cache")
    void findByReferenceId_DbFallback() throws Exception {
        StateFamily fromDb = StateFamily.builder()
                .stateFamilyId("SF-DB")
                .tenantId("pg.citya")
                .familyName("DB Family")
                .build();
        String json = objectMapper.writeValueAsString(fromDb);
        when(jdbcTemplate.queryForObject(eq(StateFamilySyncQueryBuilder.SELECT_BY_REF_SQL), eq(String.class), eq("ref-db")))
                .thenReturn(json);

        StateFamily loaded = repository.findByReferenceId("ref-db");

        assertEquals("SF-DB", loaded.getStateFamilyId());
        assertEquals(loaded, repository.findByReferenceId("ref-db"));
    }

    @Test
    @DisplayName("findByReferenceId returns null for blank id")
    void findByReferenceId_Blank() {
        assertNull(repository.findByReferenceId("  "));
    }

    @Test
    @DisplayName("findByStateFamilyId returns null when not in cache or database")
    void findByStateFamilyId_Miss() {
        when(jdbcTemplate.queryForObject(
                eq(StateFamilySyncQueryBuilder.SELECT_BY_STATE_FAMILY_ID_SQL), eq(String.class), eq("missing")))
                .thenThrow(new org.springframework.dao.EmptyResultDataAccessException(1));

        assertNull(repository.findByStateFamilyId("missing"));
        assertNull(repository.findByStateFamilyId("  "));
    }
}