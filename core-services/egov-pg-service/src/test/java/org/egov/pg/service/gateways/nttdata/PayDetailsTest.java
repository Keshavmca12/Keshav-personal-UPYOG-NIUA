package org.egov.pg.service.gateways.nttdata;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.junit.MockitoJUnitRunner;
import static org.junit.Assert.*;

@RunWith(MockitoJUnitRunner.class)
public class PayDetailsTest {

    @Test
    public void testInstantiation() {
        PayDetails payDetails = new PayDetails();
        payDetails.setProduct("NSE");
        payDetails.setAmount("100");
        payDetails.setCustAccNo("ACC1");
        payDetails.setTxnCurrency("INR");
        payDetails.setSignature("sig");
        assertEquals("NSE", payDetails.getProduct());
        assertEquals("100", payDetails.getAmount());
        assertEquals("INR", payDetails.getTxnCurrency());
    }

}
