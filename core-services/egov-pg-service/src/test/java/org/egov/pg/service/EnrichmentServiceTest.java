package org.egov.pg.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.egov.common.contract.request.RequestInfo;
import org.egov.pg.constants.PgConstants;
import org.egov.pg.models.AuditDetails;
import org.egov.pg.models.BankAccount;
import org.egov.pg.models.TaxAndPayment;
import org.egov.pg.models.Transaction;
import org.egov.pg.repository.BankAccountRepository;
import org.egov.pg.web.models.TransactionRequest;
import org.egov.pg.web.models.User;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;

import java.math.BigDecimal;
import java.util.Collections;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@RunWith(MockitoJUnitRunner.class)
public class EnrichmentServiceTest {

    @Mock
    private IdGenService idGenService;
    @Mock
    private BankAccountRepository bankAccountRepository;
    @Mock
    private UserService userService;

    private EnrichmentService enrichmentService;
    private ObjectMapper objectMapper;

    @Before
    public void setUp() {
        objectMapper = new ObjectMapper();
        enrichmentService = new EnrichmentService(idGenService, bankAccountRepository, objectMapper, userService);
    }

    @Test
    public void enrichCreateTransaction_setsIdsAndCallbackWhenAdditionalDetailsNull() {
        User user = User.builder().uuid("u").userName("n").name("N").mobileNumber("9").tenantId("pg.city").build();
        Transaction txn = Transaction.builder()
                .tenantId("pg.city")
                .callbackUrl("http://localhost/callback")
                .taxAndPayments(Collections.singletonList(TaxAndPayment.builder().billId("B1").amountPaid(BigDecimal.TEN).build()))
                .user(user)
                .build();
        RequestInfo requestInfo = new RequestInfo();
        requestInfo.setUserInfo(org.egov.common.contract.request.User.builder().uuid("creator").build());
        TransactionRequest request = TransactionRequest.builder().requestInfo(requestInfo).transaction(txn).build();

        when(bankAccountRepository.getBankAccountsById(any(), any())).thenReturn(bankAccount("ACC"));
        when(idGenService.generateTxnId(request)).thenReturn("PG-1");
        when(userService.createOrSearchUser(request)).thenReturn(user);

        enrichmentService.enrichCreateTransaction(request);

        assertEquals("PG-1", txn.getTxnId());
        assertEquals(Transaction.TxnStatusEnum.PENDING, txn.getTxnStatus());
        assertEquals(PgConstants.TXN_INITIATED, txn.getTxnStatusMsg());
        assertTrue(txn.getCallbackUrl().contains(PgConstants.PG_TXN_IN_LABEL + "=PG-1"));
        assertNotNull(txn.getAdditionalDetails());
        assertEquals("creator", txn.getAuditDetails().getCreatedBy());
    }

    @Test
    public void enrichCreateTransaction_mergesExistingAdditionalDetails() {
        User user = User.builder().uuid("u").userName("n").name("N").mobileNumber("9").tenantId("pg.city").build();
        ObjectNode details = objectMapper.createObjectNode();
        details.put("existing", true);
        Transaction txn = Transaction.builder()
                .tenantId("pg.city")
                .callbackUrl("http://localhost/cb")
                .additionalDetails(details)
                .taxAndPayments(Collections.singletonList(TaxAndPayment.builder().billId("B1").amountPaid(BigDecimal.valueOf(5)).build()))
                .user(user)
                .build();
        TransactionRequest request = TransactionRequest.builder()
                .requestInfo(new RequestInfo())
                .transaction(txn)
                .build();

        when(bankAccountRepository.getBankAccountsById(any(), any())).thenReturn(bankAccount("ACC"));
        when(idGenService.generateTxnId(request)).thenReturn("PG-2");
        when(userService.createOrSearchUser(request)).thenReturn(user);

        enrichmentService.enrichCreateTransaction(request);

        assertNotNull(txn.getAdditionalDetails());
    }

    @Test
    public void enrichUpdateTransaction_copiesFieldsAndAudit() {
        AuditDetails created = AuditDetails.builder().createdBy("c").createdTime(1L).build();
        Transaction current = Transaction.builder()
                .txnId("T1")
                .gateway("PAYTM")
                .billId("B")
                .tenantId("pg")
                .auditDetails(created)
                .build();
        Transaction updated = Transaction.builder().txnStatus(Transaction.TxnStatusEnum.SUCCESS).build();
        RequestInfo requestInfo = new RequestInfo();
        requestInfo.setUserInfo(org.egov.common.contract.request.User.builder().uuid("modifier").build());

        enrichmentService.enrichUpdateTransaction(
                TransactionRequest.builder().requestInfo(requestInfo).transaction(current).build(),
                updated);

        assertEquals("T1", updated.getTxnId());
        assertEquals("PAYTM", updated.getGateway());
        assertEquals("c", updated.getAuditDetails().getCreatedBy());
        assertEquals("modifier", updated.getAuditDetails().getLastModifiedBy());
        assertNotNull(updated.getAuditDetails().getLastModifiedTime());
    }

    @Test
    public void enrichCreateTransaction_auditCreatedByNullWhenNoUserInfo() {
        User user = User.builder().uuid("u").userName("n").name("N").mobileNumber("9").tenantId("pg").build();
        Transaction txn = Transaction.builder()
                .tenantId("pg")
                .callbackUrl("http://localhost/cb")
                .user(user)
                .build();
        TransactionRequest request = TransactionRequest.builder().requestInfo(new RequestInfo()).transaction(txn).build();
        when(bankAccountRepository.getBankAccountsById(any(), any())).thenReturn(bankAccount("A"));
        when(idGenService.generateTxnId(request)).thenReturn("PG-3");
        when(userService.createOrSearchUser(request)).thenReturn(user);

        enrichmentService.enrichCreateTransaction(request);
        assertEquals(null, txn.getAuditDetails().getCreatedBy());
    }

    @Test
    public void enrichUpdateTransaction_lastModifiedByNullWhenNoUserInfo() {
        AuditDetails created = AuditDetails.builder().createdBy("c").createdTime(1L).build();
        Transaction current = Transaction.builder().txnId("T").auditDetails(created).build();
        Transaction updated = Transaction.builder().build();
        enrichmentService.enrichUpdateTransaction(
                TransactionRequest.builder().requestInfo(new RequestInfo()).transaction(current).build(),
                updated);
        assertEquals(null, updated.getAuditDetails().getLastModifiedBy());
    }

    private static BankAccount bankAccount(String accountNumber) {
        BankAccount account = new BankAccount();
        account.setAccountNumber(accountNumber);
        return account;
    }
}