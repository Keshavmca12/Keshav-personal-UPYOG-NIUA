package org.egov.pg.service;

import org.egov.pg.constants.PgConstants;
import org.egov.pg.models.Transaction;
import org.egov.tracer.model.CustomException;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;

import java.net.URI;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static junit.framework.TestCase.assertEquals;
import static junit.framework.TestCase.assertFalse;
import static junit.framework.TestCase.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.Mockito.when;

@RunWith(MockitoJUnitRunner.class)
public class GatewayServiceTest {

    @Mock
    private Gateway activeGateway;
    @Mock
    private Gateway inactiveGateway;

    private GatewayService gatewayService;

    @Before
    public void setUp() {
        when(activeGateway.gatewayName()).thenReturn("paytm");
        when(activeGateway.isActive()).thenReturn(true);
        when(activeGateway.transactionIdKeyInResponse()).thenReturn("ORDERID");
        when(activeGateway.generateRedirectURI(any(Transaction.class))).thenReturn(URI.create("https://gateway/pay"));
        when(activeGateway.fetchStatus(any(Transaction.class), anyMap())).thenAnswer(inv -> inv.getArgument(0));

        when(inactiveGateway.gatewayName()).thenReturn("disabled");
        when(inactiveGateway.isActive()).thenReturn(false);
        when(inactiveGateway.transactionIdKeyInResponse()).thenReturn("disabledTxn");

        gatewayService = new GatewayService(java.util.Arrays.asList(activeGateway, inactiveGateway));
    }

    @Test
    public void getTxnIdIsCaseInsensitiveTest() {
        Map<String, String> params = new HashMap<>();
        params.put("orderid", "TXN-123");
        Optional<String> txnId = gatewayService.getTxnId(params);
        assertTrue(txnId.isPresent());
        assertEquals("TXN-123", txnId.get());
    }

    @Test
    public void getTxnIdFromPgLabelTest() {
        Map<String, String> params = new HashMap<>();
        params.put(PgConstants.PG_TXN_IN_LABEL, "EG_TXN");
        Optional<String> txnId = gatewayService.getTxnId(params);
        assertEquals("EG_TXN", txnId.get());
    }

    @Test
    public void getTxnIdEmptyWhenMissingTest() {
        assertFalse(gatewayService.getTxnId(Collections.singletonMap("other", "x")).isPresent());
    }

    @Test
    public void getActiveGatewaysListsRegisteredGatewaysTest() {
        Set<String> gateways = gatewayService.getActiveGateways();
        assertTrue(gateways.contains("PAYTM"));
        assertTrue(gateways.contains("DISABLED"));
    }

    @Test
    public void initiateTxnActiveGatewayTest() {
        Transaction transaction = Transaction.builder().gateway("PAYTM").build();
        URI uri = gatewayService.initiateTxn(transaction);
        assertEquals("https://gateway/pay", uri.toString());
    }

    @Test(expected = CustomException.class)
    public void initiateTxnInactiveGatewayTest() {
        gatewayService.initiateTxn(Transaction.builder().gateway("DISABLED").build());
    }

    @Test(expected = CustomException.class)
    public void initiateTxnUnknownGatewayTest() {
        gatewayService.initiateTxn(Transaction.builder().gateway("UNKNOWN").build());
    }

    @Test
    public void getLiveStatusDelegatesToGatewayTest() {
        Transaction current = Transaction.builder().gateway("PAYTM").txnId("T1").build();
        Transaction result = gatewayService.getLiveStatus(current, Collections.emptyMap());
        assertEquals("T1", result.getTxnId());
    }

    @Test
    public void isGatewayActiveTest() {
        assertTrue(gatewayService.isGatewayActive("PAYTM"));
        assertTrue(gatewayService.isGatewayActive("paytm"));
        assertFalse(gatewayService.isGatewayActive("DISABLED"));
        assertFalse(gatewayService.isGatewayActive("MISSING"));
    }

    @Test
    public void initiateTxnAcceptsMixedCaseGatewayNameTest() {
        Transaction transaction = Transaction.builder().gateway("paytm").build();
        URI uri = gatewayService.initiateTxn(transaction);
        assertEquals("https://gateway/pay", uri.toString());
    }

    @Test(expected = IllegalStateException.class)
    public void nullGatewayListThrowsTest() {
        new GatewayService(null);
    }

    @Test
    public void emptyGatewayListStillResolvesPgTxnLabelTest() {
        GatewayService empty = new GatewayService(Collections.emptyList());
        Optional<String> txnId = empty.getTxnId(
                Collections.singletonMap(PgConstants.PG_TXN_IN_LABEL, "ONLY-PG-LABEL"));
        assertTrue(txnId.isPresent());
        assertEquals("ONLY-PG-LABEL", txnId.get());
    }
}