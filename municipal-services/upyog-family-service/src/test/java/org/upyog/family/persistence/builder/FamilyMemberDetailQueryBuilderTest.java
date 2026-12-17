package org.upyog.family.persistence.builder;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for {@link FamilyMemberDetailQueryBuilder}.
 */
class FamilyMemberDetailQueryBuilderTest {

    private final FamilyMemberDetailQueryBuilder builder = new FamilyMemberDetailQueryBuilder();

    @Test
    @DisplayName("buildBatchSelectByMemberIdsQuery appends IN clause and ordering")
    void buildBatchSelect_PositiveCount() {
        String sql = builder.buildBatchSelectByMemberIdsQuery(
                FamilyMemberDetailQueryBuilder.SELECT_BANK_DETAILS_BASE, 2);

        assertTrue(sql.contains("WHERE member_id IN (?, ?)"));
        assertTrue(sql.endsWith("ORDER BY created_time ASC"));
        assertTrue(sql.startsWith("SELECT id, member_id"));
    }

    @Test
    @DisplayName("buildBatchSelectByMemberIdsQuery rejects non-positive memberIdCount")
    void buildBatchSelect_InvalidCount() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> builder.buildBatchSelectByMemberIdsQuery(
                        FamilyMemberDetailQueryBuilder.SELECT_POB_DETAILS_BASE, 0));
        assertEquals("memberIdCount must be positive", ex.getMessage());
    }
}