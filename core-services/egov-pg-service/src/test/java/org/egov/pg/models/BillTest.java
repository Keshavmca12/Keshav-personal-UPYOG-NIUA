package org.egov.pg.models;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.junit.MockitoJUnitRunner;
import static org.junit.Assert.*;
import java.math.BigDecimal;

@RunWith(MockitoJUnitRunner.class)
public class BillTest {

    @Test
    public void testBuilderGettersAndSetters() {
        Bill built = Bill.builder()
                .billNumber("test")
                .businessService("test")
                .consumerCode("test")
                .id("test")
                .mobileNumber("test")
                .build();
        assertNotNull(built);
        assertEquals("test", built.getBillNumber());
        built.setBillNumber("test");
    }

    @Test
    public void testEqualsAndHashCode() {
        Bill a = Bill.builder().build();
        Bill b = Bill.builder().build();
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
    }

    @Test
    public void testToString() {
        assertNotNull(Bill.builder().build().toString());
    }

    @Test
    public void testStatusEnumFromValue() {
        assertNull(Bill.StatusEnum.fromValue("UNKNOWN"));
        assertEquals(Bill.StatusEnum.ACTIVE, Bill.StatusEnum.fromValue("ACTIVE"));
        assertEquals(Bill.StatusEnum.CANCELLED, Bill.StatusEnum.fromValue("CANCELLED"));
        assertEquals(Bill.StatusEnum.PAID, Bill.StatusEnum.fromValue("PAID"));
        assertEquals(Bill.StatusEnum.EXPIRED, Bill.StatusEnum.fromValue("EXPIRED"));
        assertTrue(Bill.StatusEnum.contains("ACTIVE"));
        assertFalse(Bill.StatusEnum.contains("NOT_A_STATUS"));
    }

    @Test
    public void testAddBillDetail() {
        Bill bill = Bill.builder().build();
        BillDetail detail = BillDetail.builder().id("d1").build();
        assertTrue(bill.addBillDetail(detail));
        assertFalse(bill.addBillDetail(detail));
        assertEquals(1, bill.getBillDetails().size());
    }

}
