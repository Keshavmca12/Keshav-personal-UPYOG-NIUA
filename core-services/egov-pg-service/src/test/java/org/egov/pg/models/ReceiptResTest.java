package org.egov.pg.models;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.junit.MockitoJUnitRunner;
import static org.junit.Assert.*;

@RunWith(MockitoJUnitRunner.class)
public class ReceiptResTest {

    @Test
    public void testNoArgsConstructorAndSetters() {
        ReceiptRes res = new ReceiptRes();
        res.setReceipts(java.util.Collections.emptyList());
        assertNotNull(res.getReceipts());
        assertTrue(res.toString().contains("ReceiptRes"));
    }

}
