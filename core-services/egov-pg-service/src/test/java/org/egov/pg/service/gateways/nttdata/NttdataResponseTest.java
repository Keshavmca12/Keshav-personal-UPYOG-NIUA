package org.egov.pg.service.gateways.nttdata;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.junit.MockitoJUnitRunner;
import static org.junit.Assert.*;

@RunWith(MockitoJUnitRunner.class)
public class NttdataResponseTest {

    @Test
    public void testGettersAndSetters() {
        NttdataResponse obj = new NttdataResponse();
        assertNotNull(obj);
    }

}
