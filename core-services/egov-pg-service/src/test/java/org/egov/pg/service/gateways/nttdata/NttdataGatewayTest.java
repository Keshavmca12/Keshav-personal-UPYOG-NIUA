package org.egov.pg.service.gateways.nttdata;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.egov.pg.service.gateways.GatewayTestFixtures;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.junit.MockitoJUnitRunner;
import org.springframework.core.env.Environment;

import static junit.framework.TestCase.assertEquals;
import static junit.framework.TestCase.assertNull;
import static junit.framework.TestCase.assertTrue;

@RunWith(MockitoJUnitRunner.class)
public class NttdataGatewayTest {

    private NttdataGateway nttdataGateway;

    @Before
    public void setUp() {
        Environment environment = GatewayTestFixtures.environmentWith(GatewayTestFixtures.nttdataEnv());
        nttdataGateway = new NttdataGateway(new ObjectMapper(), environment);
    }

    @Test
    public void metadataTest() {
        assertTrue(nttdataGateway.isActive());
        assertEquals("NTTDATA", nttdataGateway.gatewayName());
        assertEquals("transactionId", nttdataGateway.transactionIdKeyInResponse());
        assertNull(nttdataGateway.generateRedirectFormData(GatewayTestFixtures.sampleTransaction()));
    }

}