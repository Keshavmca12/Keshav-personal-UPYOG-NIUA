package org.egov.pg.service.gateways.nttdata;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.egov.pg.models.Transaction;
import org.egov.pg.service.gateways.GatewayTestFixtures;
import org.egov.tracer.model.CustomException;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.junit.MockitoJUnitRunner;
import org.springframework.core.env.Environment;

import java.lang.reflect.Method;

import static junit.framework.TestCase.assertEquals;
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
    }

    @Test(expected = CustomException.class)
    public void generateRedirectUriFailsWithoutRemoteTokenTest() {
        nttdataGateway.generateRedirectURI(GatewayTestFixtures.sampleTransaction());
    }

    @Test(expected = CustomException.class)
    public void fetchStatusFailsWithoutRemoteApiTest() {
        nttdataGateway.fetchStatus(GatewayTestFixtures.sampleTransaction(), java.util.Collections.emptyMap());
    }

    @Test
    public void transformRawResponseSuccessTest() throws Exception {
        ResponseDetails responseDetails = new ResponseDetails();
        responseDetails.setStatusCode("OTS0000");
        responseDetails.setMessage("success");

        PayDetails payDetails = new PayDetails();
        payDetails.setTotalAmount("100.00");

        BankDetails bankDetails = new BankDetails();
        bankDetails.setBankTxnId("BANK123");

        PayModeSpecificData payModeSpecificData = new PayModeSpecificData();
        payModeSpecificData.setBankDetails(bankDetails);

        PayInstrument payInstrument = new PayInstrument();
        payInstrument.setResponseDetails(responseDetails);
        payInstrument.setPayDetails(payDetails);
        payInstrument.setPayModeSpecificData(payModeSpecificData);

        ResponseParser parser = new ResponseParser();
        parser.setPayInstrument(java.util.Collections.singletonList(payInstrument));

        Transaction current = GatewayTestFixtures.sampleTransaction();
        Method method = NttdataGateway.class.getDeclaredMethod("transformRawResponse", ResponseParser.class, Transaction.class);
        method.setAccessible(true);
        Transaction result = (Transaction) method.invoke(nttdataGateway, parser, current);

        assertEquals(Transaction.TxnStatusEnum.SUCCESS, result.getTxnStatus());
        assertEquals("BANK123", result.getGatewayTxnId());
    }

    @Test
    public void transformRawResponsePendingTest() throws Exception {
        ResponseDetails responseDetails = new ResponseDetails();
        responseDetails.setStatusCode("OTS0551");
        responseDetails.setMessage("pending");

        BankDetails bankDetails = new BankDetails();
        bankDetails.setBankTxnId("BANK999");

        PayModeSpecificData payModeSpecificData = new PayModeSpecificData();
        payModeSpecificData.setBankDetails(bankDetails);

        PayInstrument payInstrument = new PayInstrument();
        payInstrument.setResponseDetails(responseDetails);
        payInstrument.setPayModeSpecificData(payModeSpecificData);

        ResponseParser parser = new ResponseParser();
        parser.setPayInstrument(java.util.Collections.singletonList(payInstrument));

        Method method = NttdataGateway.class.getDeclaredMethod("transformRawResponse", ResponseParser.class, Transaction.class);
        method.setAccessible(true);
        Transaction result = (Transaction) method.invoke(nttdataGateway, parser, GatewayTestFixtures.sampleTransaction());
        assertEquals(Transaction.TxnStatusEnum.PENDING, result.getTxnStatus());
    }
}