package org.egov.pg.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.egov.common.contract.request.RequestInfo;
import org.egov.pg.config.AppProperties;
import org.egov.pg.models.AuditDetails;
import org.egov.pg.models.CollectionPayment;
import org.egov.pg.models.CollectionPaymentResponse;
import org.egov.pg.models.TaxAndPayment;
import org.egov.pg.models.Transaction;
import org.egov.pg.models.enums.CollectionPaymentModeEnum;
import org.egov.pg.repository.ServiceCallRepository;
import org.egov.pg.web.models.TransactionRequest;
import org.egov.pg.web.models.User;
import org.egov.tracer.model.CustomException;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@RunWith(MockitoJUnitRunner.class)
public class PaymentsServiceTest {

    @Mock
    private ServiceCallRepository repository;
    @Mock
    private AppProperties props;

    private PaymentsService paymentsService;
    private ObjectMapper mapper;

    @Before
    public void setUp() {
        mapper = new ObjectMapper();
        paymentsService = new PaymentsService(repository, props, mapper);
        when(props.getCollectionServiceHost()).thenReturn("http://collection/");
        when(props.getPaymentCreatePath()).thenReturn("create");
        when(props.getPaymentValidatePath()).thenReturn("validate");
    }

    @Test
    public void getPaymentFromTransaction_mapsTaxLines() {
        TransactionRequest request = sampleRequest();
        CollectionPayment payment = paymentsService.getPaymentFromTransaction(request);
        assertEquals("pg", payment.getTenantId());
        assertEquals(CollectionPaymentModeEnum.ONLINE, payment.getPaymentMode());
        assertEquals(1, payment.getPaymentDetails().size());
        assertEquals("B1", payment.getPaymentDetails().get(0).getBillId());
    }

    @Test
    public void registerPayment_returnsPaymentFromCollectionService() {
        TransactionRequest request = sampleRequest();
        CollectionPayment expected = CollectionPayment.builder().tenantId("pg").build();
        CollectionPaymentResponse response = CollectionPaymentResponse.builder()
                .payments(Collections.singletonList(expected))
                .build();
        when(repository.fetchResult(anyString(), any())).thenReturn(Optional.of(mapper.convertValue(response, Map.class)));

        CollectionPayment result = paymentsService.registerPayment(request);
        assertEquals("pg", result.getTenantId());
    }

    @Test(expected = CustomException.class)
    public void registerPayment_failsWhenEmptyPaymentsList() {
        when(repository.fetchResult(anyString(), any())).thenReturn(Optional.of(Collections.singletonMap("Payments", Collections.emptyList())));
        paymentsService.registerPayment(sampleRequest());
    }

    @Test(expected = CustomException.class)
    public void registerPayment_failsWhenNoResponse() {
        when(repository.fetchResult(anyString(), any())).thenReturn(Optional.empty());
        paymentsService.registerPayment(sampleRequest());
    }

    @Test(expected = CustomException.class)
    public void registerPayment_failsOnParseError() {
        when(repository.fetchResult(anyString(), any())).thenReturn(Optional.of("not-a-map"));
        paymentsService.registerPayment(sampleRequest());
    }

    @Test
    public void validatePayment_returnsPayment() {
        TransactionRequest request = sampleRequest();
        CollectionPayment expected = CollectionPayment.builder().tenantId("pg").build();
        when(repository.fetchResult(anyString(), any())).thenReturn(Optional.of(
                Collections.singletonMap("Payments", Collections.singletonList(mapper.convertValue(expected, Map.class)))));
        CollectionPayment result = paymentsService.validatePayment(request);
        assertNotNull(result);
    }

    @Test(expected = CustomException.class)
    public void validatePayment_failsWhenEmpty() {
        when(repository.fetchResult(anyString(), any())).thenReturn(Optional.of(Collections.singletonMap("Payments", Collections.emptyList())));
        paymentsService.validatePayment(sampleRequest());
    }

    @Test(expected = CustomException.class)
    public void validatePayment_failsWhenAbsent() {
        when(repository.fetchResult(anyString(), any())).thenReturn(Optional.empty());
        paymentsService.validatePayment(sampleRequest());
    }

    @Test(expected = CustomException.class)
    public void validatePayment_parseError() {
        when(repository.fetchResult(anyString(), any())).thenReturn(Optional.of(42));
        paymentsService.validatePayment(sampleRequest());
    }

    private TransactionRequest sampleRequest() {
        ObjectNode details = mapper.createObjectNode();
        User user = User.builder().name("Citizen").mobileNumber("999").build();
        Transaction txn = Transaction.builder()
                .tenantId("pg")
                .txnId("PG-TXN")
                .txnAmount("100")
                .taxAndPayments(Collections.singletonList(TaxAndPayment.builder().billId("B1").amountPaid(BigDecimal.valueOf(100)).build()))
                .user(user)
                .additionalDetails(details)
                .auditDetails(AuditDetails.builder().createdTime(1000L).build())
                .build();
        return TransactionRequest.builder().requestInfo(new RequestInfo()).transaction(txn).build();
    }
}