package org.egov.pg.service.gateways.paygov;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.egov.pg.constants.PgConstants;
import org.egov.pg.models.Transaction;
import org.egov.pg.repository.PgDetailRepository;
import org.egov.pg.service.gateways.GatewayTestFixtures;
import org.egov.tracer.model.CustomException;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import static junit.framework.TestCase.assertEquals;
import static junit.framework.TestCase.assertNotNull;
import static junit.framework.TestCase.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@RunWith(MockitoJUnitRunner.class)
public class PayGovGatewayTest {

    @Mock
    private RestTemplate restTemplate;
    @Mock
    private PgDetailRepository pgDetailRepository;

    private PayGovGateway payGovGateway;
    private String secretKey;

    @Before
    public void setUp() {
        Map<String, String> envMap = GatewayTestFixtures.paygovEnv();
        secretKey = envMap.get("paygov.merchant.secret.key");
        Environment environment = GatewayTestFixtures.environmentWith(envMap);
        payGovGateway = new PayGovGateway(restTemplate, environment, new ObjectMapper(), pgDetailRepository);
    }

    @Test
    public void metadataAndRedirectUriTest() {
        assertTrue(payGovGateway.isActive());
        assertEquals("paygov", payGovGateway.gatewayName());
        assertEquals("vpc_MerchTxnRef", payGovGateway.transactionIdKeyInResponse());

        URI uri = payGovGateway.generateRedirectURI(GatewayTestFixtures.sampleTransaction());
        assertNotNull(uri);
        assertTrue(uri.toString().contains("checksum="));
        assertTrue(uri.toString().contains("orderId=PG_TXN_001"));
    }

    @Test
    public void generateRedirectFormDataTest() {
        Transaction txn = GatewayTestFixtures.sampleTransaction();
        txn.setCallbackUrl("https://upyog.niua.org/citizen/return?x=1");
        String formData = payGovGateway.generateRedirectFormData(txn);
        assertNotNull(formData);
        assertTrue(formData.contains("orderId"));
    }

    @Test
    public void fetchStatusSuccessResponseTest() {
        String body = buildSignedSuccessResponse();
        when(restTemplate.exchange(any(String.class), eq(HttpMethod.POST), any(HttpEntity.class), eq(String.class)))
                .thenReturn(new ResponseEntity<>(body, HttpStatus.OK));

        Transaction result = payGovGateway.fetchStatus(GatewayTestFixtures.sampleTransaction(), new HashMap<>());
        assertEquals(Transaction.TxnStatusEnum.SUCCESS, result.getTxnStatus());
        assertEquals(PgConstants.TXN_SUCCESS, result.getTxnStatusMsg());
    }

    @Test
    public void fetchStatus404ReturnsFailureTest() {
        String errorJson = "{\"errorCode\":\"404\",\"errorMessage\":\"not found\"}";
        when(restTemplate.exchange(any(String.class), eq(HttpMethod.POST), any(HttpEntity.class), eq(String.class)))
                .thenThrow(HttpClientErrorException.create(HttpStatus.NOT_FOUND, "404", null,
                        errorJson.getBytes(StandardCharsets.UTF_8), StandardCharsets.UTF_8));

        Transaction result = payGovGateway.fetchStatus(GatewayTestFixtures.sampleTransaction(), Collections.emptyMap());
        assertEquals(Transaction.TxnStatusEnum.FAILURE, result.getTxnStatus());
        assertEquals("404", result.getGatewayStatusCode());
    }

    @Test(expected = CustomException.class)
    public void fetchStatusRestClientErrorTest() {
        when(restTemplate.exchange(any(String.class), eq(HttpMethod.POST), any(HttpEntity.class), eq(String.class)))
                .thenThrow(new RestClientException("down"));
        payGovGateway.fetchStatus(GatewayTestFixtures.sampleTransaction(), Collections.emptyMap());
    }

    @Test
    public void fetchStatusFailureResponseTest() {
        String message = String.join("|",
                "F",
                "UATMERCHANT",
                "PG_TXN_001",
                "PT001",
                "UPI",
                "pay_REF",
                "400",
                "PAYMENT_DECLINED_A",
                "Payment failed",
                "2020-07-22 17:06:06.366");
        String checksum = PayGovUtils.generateCRC32Checksum(message, secretKey);
        String body = message + "|" + checksum;
        when(restTemplate.exchange(any(String.class), eq(HttpMethod.POST), any(HttpEntity.class), eq(String.class)))
                .thenReturn(new ResponseEntity<>(body, HttpStatus.OK));

        Transaction result = payGovGateway.fetchStatus(GatewayTestFixtures.sampleTransaction(), Collections.emptyMap());
        assertEquals(Transaction.TxnStatusEnum.FAILURE, result.getTxnStatus());
        assertEquals("Transaction Failed At Aggregator", result.getTxnStatusMsg());
    }

    @Test
    public void fetchStatus408ReturnsFailureTest() {
        String errorJson = "{\"errorCode\":\"408\",\"errorMessage\":\"timeout\"}";
        when(restTemplate.exchange(any(String.class), eq(HttpMethod.POST), any(HttpEntity.class), eq(String.class)))
                .thenThrow(HttpClientErrorException.create(HttpStatus.REQUEST_TIMEOUT, "408", null,
                        errorJson.getBytes(StandardCharsets.UTF_8), StandardCharsets.UTF_8));

        Transaction result = payGovGateway.fetchStatus(GatewayTestFixtures.sampleTransaction(), Collections.emptyMap());
        assertEquals(Transaction.TxnStatusEnum.FAILURE, result.getTxnStatus());
        assertEquals("408", result.getGatewayStatusCode());
    }

    @Test
    public void generateRedirectUriModuleMappingTest() {
        Transaction txn = GatewayTestFixtures.sampleTransaction();
        txn.setModule("SW");
        URI uri = payGovGateway.generateRedirectURI(txn);
        assertTrue(uri.toString().contains("serviceId=SW001"));
    }

    @Test
    public void generateRedirectUriUsesPlaceholderMobileWhenMissingTest() {
        Transaction txn = GatewayTestFixtures.sampleTransaction();
        txn.getUser().setMobileNumber(null);
        URI uri = payGovGateway.generateRedirectURI(txn);
        assertNotNull(uri);
    }

    private String buildSignedSuccessResponse() {
        String message = String.join("|",
                "S",
                "0100",
                "UATMERCHANT",
                "PT001",
                "PG_TXN_001",
                "user-uuid-1",
                "100.00",
                "INR",
                "UPI",
                "20-07-2020",
                "13557",
                "pay_REF",
                "A",
                "111111",
                "111111",
                "111111",
                "CC001",
                "PT001",
                "",
                "");
        String checksum = PayGovUtils.generateCRC32Checksum(message, secretKey);
        return message + "|" + checksum;
    }
}