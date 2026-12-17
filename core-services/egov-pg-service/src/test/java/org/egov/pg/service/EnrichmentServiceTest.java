package org.egov.pg.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.egov.common.contract.request.RequestInfo;
import org.egov.pg.constants.PgConstants;
import org.egov.pg.models.AuditDetails;
import org.egov.pg.models.BankAccount;
import org.egov.pg.models.TaxAndPayment;
import org.egov.pg.models.Transaction;
import org.egov.pg.models.Transaction.TxnStatusEnum;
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
import java.util.HashMap;
import java.util.Map;

import static junit.framework.TestCase.assertEquals;
import static junit.framework.TestCase.assertNotNull;
import static junit.framework.TestCase.assertTrue;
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

    private ObjectMapper objectMapper;
    private EnrichmentService enrichmentService;

    @Before
    public void setUp() {
        objectMapper = new ObjectMapper();
        enrichmentService = new EnrichmentService(idGenService, bankAccountRepository, objectMapper, userService);
    }

    @Test
    public void enrichCreateTransactionWithNullAdditionalDetailsTest() {
        TransactionRequest request = buildRequest(null);
        when(bankAccountRepository.getBankAccountsById(any(), any())).thenReturn(bankAccount("ACC1"));
        when(idGenService.generateTxnId(request)).thenReturn("TXN_GEN_1");
        when(userService.createOrSearchUser(request)).thenReturn(request.getTransaction().getUser());

        enrichmentService.enrichCreateTransaction(request);

        Transaction txn = request.getTransaction();
        assertEquals("TXN_GEN_1", txn.getTxnId());
        assertEquals(TxnStatusEnum.PENDING, txn.getTxnStatus());
        assertEquals(PgConstants.TXN_INITIATED, txn.getTxnStatusMsg());
        assertNotNull(txn.getAdditionalDetails());
        assertTrue(txn.getCallbackUrl().contains(PgConstants.PG_TXN_IN_LABEL + "=TXN_GEN_1"));
        assertNotNull(txn.getAuditDetails());
    }

    @Test
    public void enrichCreateTransactionMergesExistingAdditionalDetailsTest() {
        Map<String, Object> existing = new HashMap<>();
        existing.put("existingKey", "existingValue");
        TransactionRequest request = buildRequest(existing);
        when(bankAccountRepository.getBankAccountsById(any(), any())).thenReturn(bankAccount("ACC1"));
        when(idGenService.generateTxnId(request)).thenReturn("TXN_GEN_2");
        when(userService.createOrSearchUser(request)).thenReturn(request.getTransaction().getUser());

        enrichmentService.enrichCreateTransaction(request);

        Transaction txn = request.getTransaction();
        assertNotNull(txn.getAdditionalDetails());
    }

    @Test
    public void enrichCreateTransactionWithNullRequestUserTest() {
        TransactionRequest request = buildRequest(null);
        request.getRequestInfo().setUserInfo(null);
        when(bankAccountRepository.getBankAccountsById(any(), any())).thenReturn(bankAccount("ACC1"));
        when(idGenService.generateTxnId(request)).thenReturn("TXN_GEN_3");
        when(userService.createOrSearchUser(request)).thenReturn(request.getTransaction().getUser());

        enrichmentService.enrichCreateTransaction(request);
        assertEquals(null, request.getTransaction().getAuditDetails().getCreatedBy());
    }

    @Test
    public void enrichUpdateTransactionWithNullRequestUserTest() {
        AuditDetails existingAudit = AuditDetails.builder().createdBy("creator").createdTime(100L).build();
        Transaction current = Transaction.builder().txnId("TXN1").auditDetails(existingAudit).build();
        Transaction updated = Transaction.builder().build();
        RequestInfo requestInfo = new RequestInfo();
        TransactionRequest request = TransactionRequest.builder().requestInfo(requestInfo).transaction(current).build();

        enrichmentService.enrichUpdateTransaction(request, updated);
        assertEquals(null, updated.getAuditDetails().getLastModifiedBy());
    }

    @Test
    public void enrichUpdateTransactionCopiesFieldsTest() {
        AuditDetails existingAudit = AuditDetails.builder().createdBy("creator").createdTime(100L).build();
        ObjectNode additional = objectMapper.createObjectNode();
        additional.put("key", "value");

        Transaction current = Transaction.builder()
                .txnId("TXN1")
                .gateway("PAYTM")
                .billId("BILL1")
                .productInfo("Tax")
                .tenantId("pb.amritsar")
                .user(User.builder().name("U").build())
                .additionalDetails(additional)
                .taxAndPayments(Collections.singletonList(TaxAndPayment.builder().billId("B1").amountPaid(new BigDecimal("10")).build()))
                .consumerCode("CC1")
                .txnStatusMsg("msg")
                .auditDetails(existingAudit)
                .build();

        Transaction updated = Transaction.builder().txnStatus(TxnStatusEnum.SUCCESS).build();
        RequestInfo requestInfo = new RequestInfo();
        requestInfo.setUserInfo(org.egov.common.contract.request.User.builder().uuid("modifier").build());
        TransactionRequest request = TransactionRequest.builder()
                .requestInfo(requestInfo)
                .transaction(current)
                .build();

        enrichmentService.enrichUpdateTransaction(request, updated);

        assertEquals("TXN1", updated.getTxnId());
        assertEquals("PAYTM", updated.getGateway());
        assertEquals("modifier", updated.getAuditDetails().getLastModifiedBy());
        assertEquals("creator", updated.getAuditDetails().getCreatedBy());
        assertEquals(additional, updated.getAdditionalDetails());
    }

    private TransactionRequest buildRequest(Object additionalDetails) {
        User user = User.builder()
                .uuid("u1")
                .name("Citizen")
                .userName("Citizen")
                .mobileNumber("9999999999")
                .tenantId("pb.amritsar")
                .build();
        Transaction transaction = Transaction.builder()
                .callbackUrl("https://example.org/citizen/pay/return")
                .tenantId("pb.amritsar")
                .taxAndPayments(Collections.singletonList(TaxAndPayment.builder().billId("BILL").amountPaid(new BigDecimal("100")).build()))
                .user(user)
                .additionalDetails(additionalDetails)
                .build();
        RequestInfo requestInfo = new RequestInfo();
        requestInfo.setUserInfo(org.egov.common.contract.request.User.builder().uuid("req-user").build());
        return TransactionRequest.builder().requestInfo(requestInfo).transaction(transaction).build();
    }

    private static BankAccount bankAccount(String accountNumber) {
        BankAccount bankAccount = new BankAccount();
        bankAccount.setAccountNumber(accountNumber);
        return bankAccount;
    }
}