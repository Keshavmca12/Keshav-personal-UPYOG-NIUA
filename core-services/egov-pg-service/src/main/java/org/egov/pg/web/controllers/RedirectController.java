package org.egov.pg.web.controllers;

import java.util.List;

import org.egov.pg.constants.PgConstants;
import org.egov.pg.models.Transaction;
import org.egov.pg.service.TransactionService;
import org.egov.pg.web.models.TransactionCriteria;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.util.UriComponentsBuilder;

import lombok.extern.slf4j.Slf4j;

@Controller
@Slf4j
public class RedirectController {

    private static final String GATEWAY_PAYGOV = "PAYGOV";
    private static final String GATEWAY_NTTDATA = "NTTDATA";
    private static final String EG_PG_TXN_ID_PARAM = "eg_pg_txnid";
    private static final String ENC_DATA_PARAM = "encData";
    private static final String MERCH_ID_PARAM = "merchId";

    @Value("${egov.default.citizen.url}")
    private String defaultURL;

    @Value("${paygov.original.return.url.key}")
    private String returnUrlKey;

    private final TransactionService transactionService;

    public RedirectController(TransactionService transactionService) {
        this.transactionService = transactionService;
    }

    @PostMapping(value = "/transaction/v1/_redirect", consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
    public ResponseEntity<Object> method(
            @RequestBody MultiValueMap<String, String> formData,
            @RequestParam(value = "originalreturnurl", required = false) String originalReturnUrlParam,
            @RequestParam(value = "eg_pg_txnid", required = false) String txnIdParam,
            @RequestParam(value = "amp;eg_pg_txnid", required = false) String txnIdParamNTT) {

        String returnURL = originalReturnUrlParam;
        String txnId = resolveTxnId(formData, txnIdParam, txnIdParamNTT, returnURL);

        if (returnURL == null && formData.get(returnUrlKey) != null) {
            returnURL = formData.get(returnUrlKey).get(0);
        }

        log.info("returnUrl in redirect::::{}", returnURL);
        log.info("txn Id{}", txnId);

        String gateway = resolveGateway(txnId);
        HttpHeaders httpHeaders = buildRedirectHeaders(formData, returnURL, txnId, gateway);

        return new ResponseEntity<>(httpHeaders, HttpStatus.FOUND);
    }

    private String resolveTxnId(MultiValueMap<String, String> formData, String txnIdParam, String txnIdParamNTT,
                                String returnURL) {
        String txnId = txnIdParam;
        if (txnId == null) {
            txnId = txnIdParamNTT;
        }

        if (formData.get(PgConstants.PG_TXN_IN_LABEL) != null && txnId == null) {
            txnId = formData.get(PgConstants.PG_TXN_IN_LABEL).get(0);
            if (txnId == null && returnURL != null && returnURL.contains(PgConstants.PG_TXN_IN_LABEL + "=")) {
                txnId = returnURL.split(PgConstants.PG_TXN_IN_LABEL + "=")[1];
            }
        } else if (formData.get(PgConstants.PG_TXN_IN_LABEL_NTTDATA) != null && txnId == null) {
            txnId = formData.get(PgConstants.PG_TXN_IN_LABEL_NTTDATA).get(0);
        } else if (returnURL != null && returnURL.contains(PgConstants.PG_TXN_IN_LABEL) && txnId == null) {
            txnId = returnURL.split(PgConstants.PG_TXN_IN_LABEL + "=")[1];
        }
        return txnId;
    }

    private String resolveGateway(String txnId) {
        if (txnId == null) {
            return null;
        }
        TransactionCriteria critria = new TransactionCriteria();
        critria.setTxnId(txnId);
        List<Transaction> transactions = transactionService.getTransactions(critria);
        if (!transactions.isEmpty()) {
            return transactions.get(0).getGateway();
        }
        return null;
    }

    private HttpHeaders buildRedirectHeaders(MultiValueMap<String, String> formData, String returnURL, String txnId,
                                             String gateway) {
        HttpHeaders httpHeaders = new HttpHeaders();
        if (gateway != null && gateway.equalsIgnoreCase(GATEWAY_PAYGOV)) {
            String redirectTarget = returnURL;
            if (returnURL != null) {
                redirectTarget = returnURL + "&" + EG_PG_TXN_ID_PARAM + "=" + txnId;
            }
            formData.remove(returnUrlKey);
            formData.add(EG_PG_TXN_ID_PARAM, txnId);
            httpHeaders.setLocation(UriComponentsBuilder.fromHttpUrl(redirectTarget)
                    .queryParams(formData).build().encode().toUri());
        } else if (gateway != null && gateway.equalsIgnoreCase(GATEWAY_NTTDATA)) {
            String redirectTarget;
            if (returnURL != null) {
                redirectTarget = returnURL + "&" + EG_PG_TXN_ID_PARAM + "=" + txnId;
            } else {
                redirectTarget = defaultURL;
            }
            formData.remove(returnUrlKey);
            formData.remove(ENC_DATA_PARAM);
            formData.remove(MERCH_ID_PARAM);
            formData.remove(PgConstants.PG_TXN_IN_LABEL_NTTDATA);

            httpHeaders.setLocation(UriComponentsBuilder.fromHttpUrl(redirectTarget)
                    .queryParams(formData).build().encode().toUri());
        } else {
            String fallbackUrl = returnURL;
            if (fallbackUrl == null && formData.get(returnUrlKey) != null) {
                fallbackUrl = formData.get(returnUrlKey).get(0);
            }
            if (fallbackUrl == null) {
                fallbackUrl = defaultURL;
            }
            httpHeaders.setLocation(UriComponentsBuilder.fromHttpUrl(fallbackUrl)
                    .queryParams(formData).build().encode().toUri());
        }
        return httpHeaders;
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Object> handleError(Exception e) {
        log.error("EXCEPTION_WHILE_REDIRECTING", e);
        HttpHeaders httpHeaders = new HttpHeaders();
        httpHeaders.setLocation(UriComponentsBuilder.fromHttpUrl(defaultURL).build().encode().toUri());
        return new ResponseEntity<>(httpHeaders, HttpStatus.FOUND);
    }

}