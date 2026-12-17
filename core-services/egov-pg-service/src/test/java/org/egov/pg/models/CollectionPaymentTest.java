package org.egov.pg.models;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.junit.MockitoJUnitRunner;
import static org.junit.Assert.*;
import java.math.BigDecimal;

@RunWith(MockitoJUnitRunner.class)
public class CollectionPaymentTest {

    @Test
    public void testBuilderGettersAndSetters() {
        CollectionPayment built = CollectionPayment.builder()
                .fileStoreId("test")
                .id("test")
                .ifscCode("test")
                .instrumentNumber("test")
                .mobileNumber("test")
                .build();
        assertNotNull(built);
        assertEquals("test", built.getFileStoreId());
        built.setFileStoreId("test");
    }

    @Test
    public void testEqualsAndHashCode() {
        CollectionPayment a = CollectionPayment.builder().build();
        CollectionPayment b = CollectionPayment.builder().build();
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
    }

    @Test
    public void testToString() {
        assertNotNull(CollectionPayment.builder().build().toString());
    }

}
