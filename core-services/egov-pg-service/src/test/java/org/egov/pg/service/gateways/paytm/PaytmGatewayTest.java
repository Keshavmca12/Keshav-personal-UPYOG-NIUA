package org.egov.pg.service.gateways.paytm;

import org.egov.pg.service.gateways.GatewayTestFixtures;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;
import org.springframework.core.env.Environment;
import org.springframework.web.client.RestTemplate;

import static junit.framework.TestCase.assertEquals;
import static junit.framework.TestCase.assertTrue;

@RunWith(MockitoJUnitRunner.class)
public class PaytmGatewayTest {

    @Mock
    private RestTemplate restTemplate;

    private PaytmGateway paytmGateway;

    @Before
    public void setUp() {
        Environment environment = GatewayTestFixtures.environmentWith(GatewayTestFixtures.paytmEnv());
        paytmGateway = new PaytmGateway(restTemplate, environment);
    }

    @Test
    public void metadataTest() {
        assertTrue(paytmGateway.isActive());
        assertEquals("PAYTM", paytmGateway.gatewayName());
        assertEquals("ORDERID", paytmGateway.transactionIdKeyInResponse());
        org.junit.Assert.assertNull(paytmGateway.generateRedirectFormData(GatewayTestFixtures.sampleTransaction()));
    }

}