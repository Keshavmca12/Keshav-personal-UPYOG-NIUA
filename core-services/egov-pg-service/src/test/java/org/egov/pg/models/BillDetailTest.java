package org.egov.pg.models;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.junit.MockitoJUnitRunner;
import static org.junit.Assert.*;
import java.math.BigDecimal;

@RunWith(MockitoJUnitRunner.class)
public class BillDetailTest {

    @Test
    public void testBuilderGettersAndSetters() {
        BillDetail built = BillDetail.builder()
                .billDescription("test")
                .billId("test")
                .boundary("test")
                .cancellationRemarks("test")
                .channel("test")
                .build();
        assertNotNull(built);
        assertEquals("test", built.getBillDescription());
        built.setBillDescription("test");
    }

    @Test
    public void testEqualsAndHashCode() {
        BillDetail a = BillDetail.builder().build();
        BillDetail b = BillDetail.builder().build();
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
    }

    @Test
    public void testToString() {
        assertNotNull(BillDetail.builder().build().toString());
    }

}
