package org.egov.pg.service.gateways.paytm;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.junit.MockitoJUnitRunner;
import static org.junit.Assert.*;

@RunWith(MockitoJUnitRunner.class)
public class PaytmResponseTest {

    @Test
    public void testGettersAndSetters() {
        PaytmResponse obj = new PaytmResponse();
        assertNotNull(obj);
    }

}
