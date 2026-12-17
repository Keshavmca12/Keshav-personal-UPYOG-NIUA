package org.egov.pg.models.enums;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.junit.MockitoJUnitRunner;

import static org.junit.Assert.*;

@RunWith(MockitoJUnitRunner.class)
public class InstrumentStatusEnumTest {

    @Test
    public void testValuesAndValueOf() {
        assertEquals(14, InstrumentStatusEnum.values().length);
        assertNotNull(InstrumentStatusEnum.valueOf("APPROVED"));
        assertNotNull(InstrumentStatusEnum.valueOf("InstrumentStatusEnum"));
        assertNotNull(InstrumentStatusEnum.valueOf("APPROVAL_PENDING"));
        assertNotNull(InstrumentStatusEnum.valueOf("InstrumentStatusEnum"));
        assertNotNull(InstrumentStatusEnum.valueOf("TO_BE_SUBMITTED"));
        assertNotNull(InstrumentStatusEnum.valueOf("InstrumentStatusEnum"));
        assertNotNull(InstrumentStatusEnum.valueOf("REMITTED"));
        assertNotNull(InstrumentStatusEnum.valueOf("InstrumentStatusEnum"));
        assertNotNull(InstrumentStatusEnum.valueOf("REJECTED"));
        assertNotNull(InstrumentStatusEnum.valueOf("InstrumentStatusEnum"));
        assertNotNull(InstrumentStatusEnum.valueOf("CANCELLED"));
        assertNotNull(InstrumentStatusEnum.valueOf("InstrumentStatusEnum"));
        assertNotNull(InstrumentStatusEnum.valueOf("DISHONOURED"));
        assertNotNull(InstrumentStatusEnum.valueOf("InstrumentStatusEnum"));
    }

    @Test
    public void testFromValue() {
        assertNull(InstrumentStatusEnum.fromValue("UNKNOWN_VALUE_XYZ"));
    }

    @Test
    public void testCategoryAndStatusesByCategory() {
        assertTrue(InstrumentStatusEnum.APPROVED.isCategory(InstrumentStatusEnum.Category.OPEN));
        assertTrue(InstrumentStatusEnum.REJECTED.isCategory(InstrumentStatusEnum.Category.CLOSED));
        assertFalse(InstrumentStatusEnum.statusesByCategory(InstrumentStatusEnum.Category.OPEN).isEmpty());
        assertFalse(InstrumentStatusEnum.statusesByCategory(InstrumentStatusEnum.Category.CLOSED).isEmpty());
    }

    @Test
    public void testToString() {
        assertNotNull(InstrumentStatusEnum.APPROVED.toString());
    }

}
