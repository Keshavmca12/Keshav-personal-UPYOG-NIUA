package org.upyog.family.persistence.builder;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Smoke tests for {@link StateFamilySyncQueryBuilder} SQL templates.
 */
class StateFamilySyncQueryBuilderTest {

    @Test
    @DisplayName("SQL constants target ug_state_family_sync with jsonb payload")
    void sqlConstants_ContainExpectedFragments() {
        assertTrue(StateFamilySyncQueryBuilder.INSERT_SYNC_SQL.contains("ug_state_family_sync"));
        assertTrue(StateFamilySyncQueryBuilder.INSERT_SYNC_SQL.contains("?::jsonb"));
        assertTrue(StateFamilySyncQueryBuilder.SELECT_BY_REF_SQL.contains("reference_id = ?"));
        assertTrue(StateFamilySyncQueryBuilder.SELECT_BY_STATE_FAMILY_ID_SQL.contains("state_family_id = ?"));
    }
}