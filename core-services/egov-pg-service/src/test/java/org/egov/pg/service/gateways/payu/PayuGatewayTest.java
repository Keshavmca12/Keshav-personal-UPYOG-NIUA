package org.egov.pg.service.gateways.payu;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.egov.pg.models.Transaction;
import org.egov.pg.service.gateways.GatewayTestFixtures;
import org.egov.tracer.model.CustomException;
import org.egov.tracer.model.ServiceCallException;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;
import org.springframework.core.env.Environment;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.net.URI;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import static junit.framework.TestCase.assertEquals;
import static junit.framework.TestCase.assertNotNull;
import static junit.framework.TestCase.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@RunWith(MockitoJUnitRunner.class)
public class PayuGatewayTest {

    @Mock
    private RestTemplate restTemplate;

    private PayuGateway payuGateway;
    private ObjectMapper objectMapper;

    @Before
    public void setUp() {
        objectMapper = new ObjectMapper();
        Environment environment = GatewayTestFixtures.environmentWith(GatewayTestFixtures.payuEnv());
        payuGateway = new PayuGateway(restTemplate, environment, objectMapper);
    }

    @Test
    public void metadataTest() {
        assertTrue(payuGateway.isActive());
        assertEquals("PAYU", payuGateway.gatewayName());
        assertEquals("txnid", payuGateway.transactionIdKeyInResponse());
    }

    @Test
    public void generateRedirectUriTest() throws Exception {
        URI redirect = new URI("https://test.payu.in/pay?token=1");
        when(restTemplate.postForLocation(anyString(), any())).thenReturn(redirect);
        URI uri = payuGateway.generateRedirectURI(GatewayTestFixtures.sampleTransaction());
        assertEquals(redirect, uri);
    }

    @Test(expected = CustomException.class)
    public void generateRedirectUriNullLocationTest() {
        when(restTemplate.postForLocation(anyString(), any())).thenReturn(null);
        payuGateway.generateRedirectURI(GatewayTestFixtures.sampleTransaction());
    }

    @Test(expected = ServiceCallException.class)
    public void generateRedirectUriRestErrorTest() {
        when(restTemplate.postForLocation(anyString(), any())).thenThrow(new RestClientException("error"));
        payuGateway.generateRedirectURI(GatewayTestFixtures.sampleTransaction());
    }

    @Test
    public void fetchStatusViaVerifyPaymentWhenCallbackMissingTest() throws Exception {
        Transaction current = GatewayTestFixtures.sampleTransaction();
        String responseBody = "{\"transaction_details\":{\"PG_TXN_001\":{\"status\":\"success\",\"amt\":\"100.00\",\"mihpayid\":\"MID1\",\"unmappedstatus\":\"captured\",\"mode\":\"CC\"}}}";
        when(restTemplate.postForEntity(anyString(), any(), eq(String.class)))
                .thenReturn(ResponseEntity.ok(responseBody));

        Transaction result = payuGateway.fetchStatus(current, Collections.emptyMap());
        assertEquals(Transaction.TxnStatusEnum.SUCCESS, result.getTxnStatus());
        assertEquals("MID1", result.getGatewayTxnId());
    }

    @Test
    public void generateRedirectUriWithNullEmailTest() throws Exception {
        Transaction txn = GatewayTestFixtures.sampleTransaction();
        txn.getUser().setEmailId(null);
        when(restTemplate.postForLocation(anyString(), any())).thenReturn(new URI("https://test.payu.in/pay"));
        assertNotNull(payuGateway.generateRedirectURI(txn));
    }

    @Test
    public void fetchStatusCallbackSuccessWithValidHashUsesVerifyTest() throws Exception {
        PayuResponse payuResponse = buildCallbackResponse("success", "100.00");
        Map<String, String> params = objectMapper.convertValue(payuResponse, Map.class);
        String verifyBody = "{\"transaction_details\":{\"PG_TXN_001\":{\"status\":\"success\",\"amt\":\"100.00\",\"mihpayid\":\"MID2\",\"unmappedstatus\":\"captured\",\"mode\":\"CC\"}}}";
        when(restTemplate.postForEntity(anyString(), any(), eq(String.class)))
                .thenReturn(ResponseEntity.ok(verifyBody));

        Transaction result = payuGateway.fetchStatus(GatewayTestFixtures.sampleTransaction(), params);
        assertEquals(Transaction.TxnStatusEnum.SUCCESS, result.getTxnStatus());
        assertEquals("MID2", result.getGatewayTxnId());
    }

    @Test(expected = ServiceCallException.class)
    public void fetchStatusVerifyPaymentInvalidJsonTest() {
        when(restTemplate.postForEntity(anyString(), any(), eq(String.class)))
                .thenReturn(ResponseEntity.ok("not-json"));
        payuGateway.fetchStatus(GatewayTestFixtures.sampleTransaction(), Collections.emptyMap());
    }

    @Test(expected = ServiceCallException.class)
    public void fetchStatusVerifyPaymentRestErrorTest() {
        when(restTemplate.postForEntity(anyString(), any(), eq(String.class)))
                .thenThrow(new RestClientException("down"));
        payuGateway.fetchStatus(GatewayTestFixtures.sampleTransaction(), Collections.emptyMap());
    }

    @Test
    public void fetchStatusFromCallbackWithValidHashTest() throws Exception {
        PayuResponse payuResponse = new PayuResponse();
        payuResponse.setTxnid("PG_TXN_001");
        payuResponse.setAmount("100.00");
        payuResponse.setProductinfo("Property Tax");
        payuResponse.setFirstname("Test User");
        payuResponse.setEmail("test@example.com");
        payuResponse.setStatus("failure");
        payuResponse.setUdf1("");
        payuResponse.setUdf2("");
        payuResponse.setUdf3("");
        payuResponse.setUdf4("");
        payuResponse.setUdf5("");
        payuResponse.setErrorCode("E001");
        payuResponse.setErrorMessage("failed");

        String hashSequence = "eCwWELxi|failure||||||udf5|udf4|udf3|udf2|udf1|email|firstname|productinfo|amount|txnid|"
                .replace("failure", payuResponse.getStatus())
                .replace("udf5", payuResponse.getUdf5())
                .replace("udf4", payuResponse.getUdf4())
                .replace("udf3", payuResponse.getUdf3())
                .replace("udf2", payuResponse.getUdf2())
                .replace("udf1", payuResponse.getUdf1())
                .replace("email", payuResponse.getEmail())
                .replace("firstname", payuResponse.getFirstname())
                .replace("productinfo", payuResponse.getProductinfo())
                .replace("amount", payuResponse.getAmount())
                .replace("txnid", payuResponse.getTxnid())
                + "gtKFFx";
        payuResponse.setHash(sha512(hashSequence));

        Map<String, String> params = objectMapper.convertValue(payuResponse, Map.class);
        Transaction result = payuGateway.fetchStatus(GatewayTestFixtures.sampleTransaction(), params);
        assertEquals(Transaction.TxnStatusEnum.FAILURE, result.getTxnStatus());
        assertNotNull(result.getGatewayStatusCode());
    }

    private PayuResponse buildCallbackResponse(String status, String amount) throws Exception {
        PayuResponse payuResponse = new PayuResponse();
        payuResponse.setTxnid("PG_TXN_001");
        payuResponse.setAmount(amount);
        payuResponse.setProductinfo("Property Tax");
        payuResponse.setFirstname("Test User");
        payuResponse.setEmail("test@example.com");
        payuResponse.setStatus(status);
        payuResponse.setUdf1("");
        payuResponse.setUdf2("");
        payuResponse.setUdf3("");
        payuResponse.setUdf4("");
        payuResponse.setUdf5("");
        payuResponse.setMihpayid("MID1");
        payuResponse.setMode("CC");
        payuResponse.setUnmappedstatus("captured");
        payuResponse.setErrorCode("");
        payuResponse.setErrorMessage("");

        String hashSequence = "eCwWELxi|" + status + "||||||" + payuResponse.getUdf5() + "|"
                + payuResponse.getUdf4() + "|" + payuResponse.getUdf3() + "|" + payuResponse.getUdf2() + "|"
                + payuResponse.getUdf1() + "|" + payuResponse.getEmail() + "|" + payuResponse.getFirstname() + "|"
                + payuResponse.getProductinfo() + "|" + amount + "|" + payuResponse.getTxnid() + "|gtKFFx";
        payuResponse.setHash(sha512(hashSequence));
        return payuResponse;
    }

  private static String sha512(String input) throws Exception {
    java.security.MessageDigest digest = java.security.MessageDigest.getInstance("SHA-512");
        byte[] hash = digest.digest(input.getBytes());
        StringBuilder hexString = new StringBuilder();
        for (byte b : hash) {
            String hex = Integer.toHexString(0xFF & b);
            if (hex.length() == 1) {
                hexString.append('0');
            }
            hexString.append(hex);
        }
        return hexString.toString();
    }
}