package org.egov.pg.service;

import org.egov.common.contract.request.RequestInfo;
import org.egov.common.contract.request.User;
import org.egov.pg.config.AppProperties;
import org.egov.pg.models.Transaction;
import org.egov.pg.utils.NotificationUtil;
import org.egov.pg.web.models.SMSRequest;
import org.egov.pg.web.models.TransactionRequest;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;

import java.lang.reflect.Method;
import java.util.List;

import static junit.framework.TestCase.assertEquals;
import static junit.framework.TestCase.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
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
    public void smsNotificationSkipsWhenUserInfoNullTest() {
        when(appProperties.getIsSMSEnable()).thenReturn(true);
        TransactionRequest request = sampleRequest();
        request.getRequestInfo().setUserInfo(null);
        notificationService.smsNotification(request, "topic");
        verify(notificationUtil, never()).sendSMS(any());
    }

    @Test
    public void smsNotificationSkipsWhenUserNotSystemTest() {
        when(appProperties.getIsSMSEnable()).thenReturn(true);
        TransactionRequest request = sampleRequest();
        request.getRequestInfo().getUserInfo().setType("CITIZEN");
        notificationService.smsNotification(request, "topic");
        verify(notificationUtil, never()).sendSMS(any());
    }

    @Test
    public void smsNotificationSkipsWhenDisabledTest() {
        when(appProperties.getIsSMSEnable()).thenReturn(false);
        notificationService.smsNotification(sampleRequest(), "topic");
        verify(notificationUtil, never()).sendSMS(any());
    }

    @Test
    public void smsNotificationSkipsSendWhenMessageListEmptyTest() {
        when(appProperties.getIsSMSEnable()).thenReturn(true);
        when(notificationUtil.getLocalizationMessages(anyString(), any(), anyString())).thenReturn("{}");
        when(notificationUtil.getCustomizedMsg(anyString(), anyString())).thenReturn(null);
        notificationService.smsNotification(sampleRequest(), "topic");
        verify(notificationUtil, never()).sendSMS(any());
    }

    @Test
    public void smsNotificationSendsWhenSystemUserTest() {
        when(appProperties.getIsSMSEnable()).thenReturn(true);
        when(notificationUtil.getLocalizationMessages(anyString(), any(), anyString())).thenReturn("{}");
        when(notificationUtil.getCustomizedMsg(anyString(), anyString())).thenReturn("Paid {amount}");

        notificationService.smsNotification(sampleRequest(), "pg-success");

        ArgumentCaptor<List> captor = ArgumentCaptor.forClass(List.class);
        verify(notificationUtil).sendSMS(captor.capture());
        assertEquals(1, captor.getValue().size());
    }

    @Test
    public void getSmsRequestSkipsBlankMessageTest() {
        when(notificationUtil.getLocalizationMessages(anyString(), any(), anyString())).thenReturn("{}");
        when(notificationUtil.getCustomizedMsg(anyString(), anyString())).thenReturn("   ");
        assertTrue(notificationService.getSmsRequest(sampleRequest(), "topic").isEmpty());
    }

    @Test
    public void getSmsRequestBuildsMessageTest() {
        when(notificationUtil.getLocalizationMessages(anyString(), any(), anyString())).thenReturn("{}");
        when(notificationUtil.getCustomizedMsg(anyString(), anyString())).thenReturn("ok");

        List<SMSRequest> requests = notificationService.getSmsRequest(sampleRequest(), "topic");
        assertEquals(1, requests.size());
        assertEquals("9999999999", requests.get(0).getMobileNumber());
    }

    @Test
    public void getFinalMessageWithoutPlaceholdersTest() throws Exception {
        when(notificationUtil.getLocalizationMessages(anyString(), any(), anyString())).thenReturn("{}");
        when(notificationUtil.getCustomizedMsg(anyString(), anyString())).thenReturn("plain text");
        assertEquals("plain text", invokeGetFinalMessage(sampleRequest(), "FAILURE", "topic"));
    }

    @Test
    public void getFinalMessageReturnsNullWhenTemplateMissingTest() throws Exception {
        when(notificationUtil.getLocalizationMessages(anyString(), any(), anyString())).thenReturn("{}");
        when(notificationUtil.getCustomizedMsg(anyString(), anyString())).thenReturn(null);
        assertEquals(null, invokeGetFinalMessage(sampleRequest(), "FAILURE", "missing-topic"));
    }

    @Test
    public void getFinalMessageReplacesAllPlaceholdersTest() throws Exception {
        when(appProperties.getNotificationHost()).thenReturn("http://notify/");
        when(appProperties.getApplicationPayLink()).thenReturn("pay/$consumerCode/$tenantId/$businessService");
        when(notificationUtil.getLocalizationMessages(anyString(), any(), anyString())).thenReturn("{}");
        when(notificationUtil.getBusinessService(any())).thenReturn("PT");
        when(notificationUtil.getShortnerURL(anyString())).thenReturn("http://short/url");

        String template = "Amt {amount} code {consumerCode} id {txnId} reason {Payment failure reason} link {payment link}";
        when(notificationUtil.getCustomizedMsg(anyString(), anyString())).thenReturn(template);

        String result = invokeGetFinalMessage(sampleRequest(), "SUCCESS", "topic");
        assertTrue(result.contains("100"));
        assertTrue(result.contains("CC001"));
        assertTrue(result.contains("TXN1"));
        assertTrue(result.contains("failed-msg"));
        assertTrue(result.contains("http://short/url"));
    }

    private String invokeGetFinalMessage(TransactionRequest request, String status, String topic) throws Exception {
        Method method = NotificationService.class.getDeclaredMethod("getFinalMessage", TransactionRequest.class, String.class, String.class);
        method.setAccessible(true);
        return (String) method.invoke(notificationService, request, status, topic);
    }

    private TransactionRequest sampleRequest() {
        org.egov.pg.web.models.User user = org.egov.pg.web.models.User.builder()
                .name("Citizen").mobileNumber("9999999999").tenantId("pb.amritsar").build();
        Transaction transaction = Transaction.builder()
                .txnId("TXN1")
                .txnAmount("100")
                .consumerCode("CC001")
                .txnStatus(Transaction.TxnStatusEnum.FAILURE)
                .txnStatusMsg("failed-msg")
                .tenantId("pb.amritsar")
                .user(user)
                .billId("BILL1")
                .build();
        RequestInfo requestInfo = new RequestInfo();
        requestInfo.setUserInfo(User.builder().type("SYSTEM").build());
        return TransactionRequest.builder().requestInfo(requestInfo).transaction(transaction).build();
    }
}