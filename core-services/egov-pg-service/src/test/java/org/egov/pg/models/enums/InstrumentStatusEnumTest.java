package org.egov.pg.models.enums;

import org.junit.Test;

import static junit.framework.TestCase.assertEquals;
import static junit.framework.TestCase.assertFalse;
import static junit.framework.TestCase.assertNotNull;
import static junit.framework.TestCase.assertNull;
import static junit.framework.TestCase.assertTrue;

public class InstrumentStatusEnumTest {

    @Test
    public void fromValueAndCategoryTest() {
        assertEquals(InstrumentStatusEnum.APPROVED, InstrumentStatusEnum.fromValue("approved"));
        assertNull(InstrumentStatusEnum.fromValue("UNKNOWN"));
        assertTrue(InstrumentStatusEnum.APPROVED.isCategory(InstrumentStatusEnum.Category.OPEN));
        assertFalse(InstrumentStatusEnum.REJECTED.isCategory(InstrumentStatusEnum.Category.OPEN));
        assertNotNull(InstrumentStatusEnum.statusesByCategory(InstrumentStatusEnum.Category.CLOSED));
    }
}