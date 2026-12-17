package org.egov.user.domain.service.utils;

import org.egov.common.contract.request.RequestInfo;
import org.egov.tracer.kafka.CustomKafkaTemplate;
import org.egov.user.domain.model.EmailRequest;
import org.egov.user.domain.model.SMSRequest;
import org.egov.user.domain.model.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import static org.egov.user.config.UserServiceConstants.EMAIL_UPDATION_CODE;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationUtilTest {

    @Mock private CustomKafkaTemplate<String, Object> kafkaTemplate;
    @Mock private LocalizationUtil localizationUtil;
    @InjectMocks private NotificationUtil notificationUtil;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(notificationUtil, "emailNotificationTopic", "email-topic");
        ReflectionTestUtils.setField(notificationUtil, "smsNotificationTopic", "sms-topic");
    }

    @Test
    void sendEmail_publishesMessages() {
        RequestInfo ri = RequestInfo.builder().build();
        User oldU = User.builder().emailId("old@test.com").mobileNumber("999").locale("en_IN").build();
        User newU = User.builder().emailId("new@test.com").build();
        when(localizationUtil.getLocalizedMessage(EMAIL_UPDATION_CODE, "en_IN", ri))
                .thenReturn("from {oldEmail} to {newEmail}");
        notificationUtil.sendEmail(ri, oldU, newU);
        ArgumentCaptor<EmailRequest> emailCap = ArgumentCaptor.forClass(EmailRequest.class);
        ArgumentCaptor<SMSRequest> smsCap = ArgumentCaptor.forClass(SMSRequest.class);
        verify(kafkaTemplate).send(eq("email-topic"), emailCap.capture());
        verify(kafkaTemplate).send(eq("sms-topic"), smsCap.capture());
        assertEquals("from old@test.com to new@test.com", emailCap.getValue().getEmail().getBody());
        assertEquals("from old@test.com to new@test.com", smsCap.getValue().getMessage());
    }
}