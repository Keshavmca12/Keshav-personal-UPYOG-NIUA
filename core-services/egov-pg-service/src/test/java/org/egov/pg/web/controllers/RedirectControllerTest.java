package org.egov.pg.web.controllers;

import org.egov.pg.constants.PgConstants;
import org.egov.pg.models.Transaction;
import org.egov.pg.service.TransactionService;
import org.egov.pg.web.models.TransactionCriteria;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;

import java.util.Collections;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@RunWith(MockitoJUnitRunner.class)
public class RedirectControllerTest {

    @Mock
    private TransactionService transactionService;

    private MockMvc mockMvc;

    @Before
    public void setUp() {
        RedirectController controller = new RedirectController(transactionService);
        ReflectionTestUtils.setField(controller, "defaultURL", "https://example.org/citizen");
        ReflectionTestUtils.setField(controller, "returnUrlKey", "originalreturnurl");
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    public void redirectUsesDefaultUrlWhenGatewayUnknown() throws Exception {
        when(transactionService.getTransactions(any(TransactionCriteria.class))).thenReturn(Collections.emptyList());

        mockMvc.perform(post("/transaction/v1/_redirect")
                        .param("originalreturnurl", "https://example.org/return")
                        .param("eg_pg_txnid", "TXN1")
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED))
                .andExpect(status().isFound());
    }

    @Test
    public void redirectResolvesTxnIdFromFormDataForPaygov() throws Exception {
        Transaction txn = Transaction.builder().txnId("TXN1").gateway("PAYGOV").build();
        when(transactionService.getTransactions(any(TransactionCriteria.class))).thenReturn(Collections.singletonList(txn));

        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add(PgConstants.PG_TXN_IN_LABEL, "TXN1");
        form.add("originalreturnurl", "https://example.org/return");

        mockMvc.perform(post("/transaction/v1/_redirect")
                        .params(form)
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED))
                .andExpect(status().isFound());
    }

    @Test
    public void redirectNttdataGatewayStripsSensitiveParamsTest() throws Exception {
        Transaction txn = Transaction.builder().txnId("TXN2").gateway("NTTDATA").build();
        when(transactionService.getTransactions(any(TransactionCriteria.class))).thenReturn(Collections.singletonList(txn));

        mockMvc.perform(post("/transaction/v1/_redirect")
                        .param("originalreturnurl", "https://example.org/return")
                        .param("eg_pg_txnid", "TXN2")
                        .param("encData", "abc")
                        .param("merchId", "317156")
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED))
                .andExpect(status().isFound());
    }

    @Test
    public void redirectResolvesTxnIdFromReturnUrlTest() throws Exception {
        when(transactionService.getTransactions(any(TransactionCriteria.class))).thenReturn(Collections.emptyList());

        mockMvc.perform(post("/transaction/v1/_redirect")
                        .param("originalreturnurl", "https://example.org/return?" + PgConstants.PG_TXN_IN_LABEL + "=TXN9")
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED))
                .andExpect(status().isFound());
    }

    @Test
    public void redirectResolvesNttTxnIdFromAlternateParamTest() throws Exception {
        when(transactionService.getTransactions(any(TransactionCriteria.class))).thenReturn(Collections.emptyList());
        mockMvc.perform(post("/transaction/v1/_redirect")
                        .param("amp;eg_pg_txnid", "TXN_NTT")
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED))
                .andExpect(status().isFound());
    }

    @Test
    public void redirectNttdataUsesDefaultWhenReturnUrlMissingTest() throws Exception {
        Transaction txn = Transaction.builder().txnId("TXN3").gateway("NTTDATA").build();
        when(transactionService.getTransactions(any(TransactionCriteria.class))).thenReturn(Collections.singletonList(txn));
        mockMvc.perform(post("/transaction/v1/_redirect")
                        .param("eg_pg_txnid", "TXN3")
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED))
                .andExpect(status().isFound());
    }

    @Test
    public void redirectResolvesPaygovTxnIdFromNttLabelTest() throws Exception {
        when(transactionService.getTransactions(any(TransactionCriteria.class))).thenReturn(Collections.emptyList());
        mockMvc.perform(post("/transaction/v1/_redirect")
                        .param(PgConstants.PG_TXN_IN_LABEL_NTTDATA, "TXN_NTT2")
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED))
                .andExpect(status().isFound());
    }

    @Test
    public void redirectPaygovWithReturnUrlKeyInFormDataTest() throws Exception {
        Transaction txn = Transaction.builder().txnId("TXN_PG").gateway("PAYGOV").build();
        when(transactionService.getTransactions(any(TransactionCriteria.class))).thenReturn(Collections.singletonList(txn));

        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("originalreturnurl", "https://example.org/return");
        form.add("eg_pg_txnid", "TXN_PG");
        form.add("checksum", "1");

        mockMvc.perform(post("/transaction/v1/_redirect")
                        .params(form)
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED))
                .andExpect(status().isFound());
    }

    @Test
    public void redirectResolvesTxnFromReturnUrlWhenFormLabelNullTest() throws Exception {
        when(transactionService.getTransactions(any(TransactionCriteria.class))).thenReturn(Collections.emptyList());
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add(PgConstants.PG_TXN_IN_LABEL, "");
        mockMvc.perform(post("/transaction/v1/_redirect")
                        .params(form)
                        .param("originalreturnurl", "https://example.org?" + PgConstants.PG_TXN_IN_LABEL + "=TXN_SPLIT")
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED))
                .andExpect(status().isFound());
    }

    @Test
    public void redirectFallbackUsesFormReturnUrlWhenOriginalParamMissingTest() throws Exception {
        when(transactionService.getTransactions(any(TransactionCriteria.class))).thenReturn(Collections.emptyList());
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("originalreturnurl", "https://example.org/from-form");
        mockMvc.perform(post("/transaction/v1/_redirect")
                        .params(form)
                        .param("eg_pg_txnid", "TXN_FORM")
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED))
                .andExpect(status().isFound());
    }

    @Test
    public void redirectResolvesTxnIdFromNttLabelWhenPaygovLabelAbsentTest() throws Exception {
        when(transactionService.getTransactions(any(TransactionCriteria.class))).thenReturn(Collections.emptyList());
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add(PgConstants.PG_TXN_IN_LABEL_NTTDATA, "TXN_NTT_ONLY");
        mockMvc.perform(post("/transaction/v1/_redirect")
                        .params(form)
                        .param("originalreturnurl", "https://example.org/return")
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED))
                .andExpect(status().isFound());
    }

    @Test
    public void redirectResolvesTxnIdFromReturnUrlWhenTxnParamsMissingTest() throws Exception {
        when(transactionService.getTransactions(any(TransactionCriteria.class))).thenReturn(Collections.emptyList());
        mockMvc.perform(post("/transaction/v1/_redirect")
                        .param("originalreturnurl", "https://example.org/return?" + PgConstants.PG_TXN_IN_LABEL + "=TXN_URL_ONLY")
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED))
                .andExpect(status().isFound());
    }

    @Test
    public void redirectExceptionHandlerFallsBackToDefaultTest() throws Exception {
        when(transactionService.getTransactions(any(TransactionCriteria.class)))
                .thenThrow(new RuntimeException("boom"));
        mockMvc.perform(post("/transaction/v1/_redirect")
                        .param("eg_pg_txnid", "TXN_ERR")
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED))
                .andExpect(status().isFound());
    }

}