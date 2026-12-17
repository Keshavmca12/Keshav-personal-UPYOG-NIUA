package org.upyog.family.notification.channel;

import org.junit.jupiter.api.Test;
import org.upyog.family.notification.config.NotificationSettings;
import org.upyog.family.notification.model.NotificationChannelType;
import org.upyog.family.notification.model.NotificationContext;
import org.upyog.family.notification.model.NotificationRecipient;
import org.upyog.family.notification.model.RenderedNotice;
import org.upyog.family.notification.payload.SmsNotice;
import org.upyog.family.notification.support.KafkaNotificationPublisher;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

class SmsNotificationChannelTest {

    @Test
    void typeIsSms() {
        NotificationSettings settings = new NotificationSettings();
        SmsNotificationChannel channel = new SmsNotificationChannel(settings, mock(KafkaNotificationPublisher.class));
        assertEquals(NotificationChannelType.SMS, channel.type());
    }

    @Test
    void publishesDistinctMobileNumbersOnce() {
        NotificationSettings settings = new NotificationSettings();
        settings.setSmsTopic("egov.core.notification.sms");
        KafkaNotificationPublisher publisher = mock(KafkaNotificationPublisher.class);
        SmsNotificationChannel channel = new SmsNotificationChannel(settings, publisher);

        NotificationRecipient recipient = NotificationRecipient.builder().mobileNumber("9999999999").build();
        channel.dispatch(NotificationContext.builder().applicationNumber("FAM-APP-1").build(), List.of(
                new RenderedNotice(recipient, "First"),
                new RenderedNotice(recipient, "Ignored duplicate"),
                new RenderedNotice(NotificationRecipient.builder().mobileNumber("8888888888").build(), "Second"),
                new RenderedNotice(NotificationRecipient.builder().build(), "No mobile")));

        verify(publisher, times(2)).publish(eq("egov.core.notification.sms"), argThat(SmsNotice.class::isInstance));
        verify(publisher).publish(eq("egov.core.notification.sms"), argThat(payload -> {
            SmsNotice notice = (SmsNotice) payload;
            return "9999999999".equals(notice.getMobileNumber()) && "First".equals(notice.getMessage());
        }));
    }
}