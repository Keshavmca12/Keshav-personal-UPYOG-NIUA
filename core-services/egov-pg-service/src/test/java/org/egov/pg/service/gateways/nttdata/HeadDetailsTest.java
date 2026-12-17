package org.egov.pg.service.gateways.nttdata;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.junit.MockitoJUnitRunner;
import static org.junit.Assert.*;

@RunWith(MockitoJUnitRunner.class)
public class HeadDetailsTest {

    @Test
    public void testInstantiation() {
        HeadDetails details = new HeadDetails();
        details.setApi("AUTH");
        details.setVersion("OTSv1.1");
        details.setPayMode("NETBANKING");
        details.setChannel("WEB");
        details.setStage("STAGE");
        details.setPlatform("FLASH");
        details.setSource("OTS");
        assertEquals("AUTH", details.getApi());
        assertEquals("OTSv1.1", details.getVersion());
        assertNotNull(details.toString());
    }

}
