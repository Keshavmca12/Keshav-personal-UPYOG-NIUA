package org.egov.pg.service;

import org.egov.common.contract.request.RequestInfo;
import org.egov.pg.config.AppProperties;
import org.egov.pg.models.Transaction;
import org.egov.pg.utils.NotificationUtil;
import org.egov.pg.web.models.SMSRequest;
import org.egov.pg.web.models.TransactionRequest;
import org.egov.pg.web.models.User;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@RunWith(MockitoJUnitRunner.class)
public class NotificationServiceTest {

    @Mock
    private AppProperties appProperties;
    @Mock
    private NotificationUtil notificationUtil;

    private NotificationService notificationService;

    @Before
    public void setUp() {
        notificationService = new NotificationService(appProperties, notificationUtil);
    }

    @Test
    public void smsNotification_sendsWhenEnabledAndSystemUser() {
        when(appProperties.getIsSMSEnable()).thenReturn(true);
        when(appProperties.getNotificationHost()).thenReturn("http://notify/");
        when(appProperties.getApplicationPayLink()).thenReturn("/pay?c=$consumerCode&t=$tenantId&b=$businessService");
        when(notificationUtil.getLocalizationMessages(anyString(), any(), anyString())).thenReturn("{}");
        when(notificationUtil.getCustomizedMsg(anyString(), anyString())).thenReturn("Paid {amount} for {consumerCode} id {txnId} because {Payment failure reason} link {payment link}");
        when(notificationUtil.getBusinessService(any())).thenReturn("PT");
        when(notificationUtil.getShortnerURL(anyString())).thenReturn("http://short/url");

        RequestInfo requestInfo = new RequestInfo();
        requestInfo.setUserInfo(org.egov.common.contract.request.User.builder().type("SYSTEM").build());
        TransactionRequest request = TransactionRequest.builder()
                .requestInfo(requestInfo)
                .transaction(Transaction.builder()
                        .tenantId("pg.city")
                        .txnAmount("50")
                        .consumerCode("CC1")
                        .txnId("TX1")
                        .txnStatus(Transaction.TxnStatusEnum.FAILURE)
                        .txnStatusMsg("declined")
                        .user(User.builder().mobileNumber("9876543210").build())
                        .build())
                .build();

        notificationService.smsNotification(request, "topic");

        ArgumentCaptor<List<SMSRequest>> captor = ArgumentCaptor.forClass(List.class);
        verify(notificationUtil).sendSMS(captor.capture());
        assertEquals("9876543210", captor.getValue().get(0).getMobileNumber());
        assertTrue(captor.getValue().get(0).getMessage().contains("50"));
    }

    @Test
    public void smsNotification_skippedWhenSmsDisabled() {
        when(appProperties.getIsSMSEnable()).thenReturn(false);
        notificationService.smsNotification(sampleRequest(), "topic");
        verify(notificationUtil, never()).sendSMS(any());
    }

    @Test
    public void getSmsRequest_emptyWhenNoMessageTemplate() {
        when(notificationUtil.getLocalizationMessages(anyString(), any(), eq("egov-pg"))).thenReturn("{}");
        when(notificationUtil.getCustomizedMsg(anyString(), anyString())).thenReturn(null);
        List<SMSRequest> sms = notificationService.getSmsRequest(sampleRequest(), "topic");
        assertTrue(sms.isEmpty());
    }

    @Test
    public void getSmsRequest_skipsBlankMessage() {
        when(notificationUtil.getLocalizationMessages(anyString(), any(), anyString())).thenReturn("{}");
        when(notificationUtil.getCustomizedMsg(anyString(), anyString())).thenReturn("   ");
        assertTrue(notificationService.getSmsRequest(sampleRequest(), "t").isEmpty());
    }

    private TransactionRequest sampleRequest() {
        RequestInfo requestInfo = new RequestInfo();
        requestInfo.setUserInfo(org.egov.common.contract.request.User.builder().type("CITIZEN").build());
        return TransactionRequest.builder()
                .requestInfo(requestInfo)
                .transaction(Transaction.builder()
                        .tenantId("pg")
                        .txnStatus(Transaction.TxnStatusEnum.SUCCESS)
                        .user(User.builder().mobileNumber("1").build())
                        .build())
                .build();
    }
}