package org.upyog.family.notification.channel;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.upyog.family.notification.config.NotificationSettings;
import org.upyog.family.notification.model.NotificationChannelType;
import org.upyog.family.notification.model.NotificationContext;
import org.upyog.family.notification.model.NotificationRecipient;
import org.upyog.family.notification.model.RenderedNotice;
import org.upyog.family.notification.payload.UserEventRequest;
import org.upyog.family.notification.support.KafkaNotificationPublisher;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

class UserEventNotificationChannelTest {

    private NotificationSettings settings;
    private KafkaNotificationPublisher publisher;
    private UserEventNotificationChannel channel;

    @BeforeEach
    void setUp() {
        settings = new NotificationSettings();
        settings.setUserEventTopic("egov.user.events.create");
        settings.setEventType("FAMILY");
        settings.setEventName("Family application");
        settings.setEventPostedBy("SYSTEM-FAMILY");
        settings.setViewApplicationTriggers("APPROVED,PENDING_FOR_CITIZEN_ACTION");
        settings.setViewApplicationCode("VIEW");
        settings.setViewApplicationLink("family/$applicationNo/view?tenant=$tenantId");
        settings.setUiHost("https://upyog.example.org");
        publisher = mock(KafkaNotificationPublisher.class);
        channel = new UserEventNotificationChannel(settings, publisher);
    }

    @Test
    void typeIsEvent() {
        assertEquals(NotificationChannelType.EVENT, channel.type());
    }

    @Test
    void skipsPublishWhenNoUserUuids() {
        channel.dispatch(NotificationContext.builder().applicationNumber("FAM-APP-1").build(), List.of(
                new RenderedNotice(NotificationRecipient.builder().mobileNumber("9999999999").build(), "msg")));

        verify(publisher, never()).publish(eq(settings.getUserEventTopic()), argThat(UserEventRequest.class::isInstance));
    }

    @Test
    void attachesViewActionForConfiguredStatus() {
        channel.dispatch(NotificationContext.builder()
                        .tenantId("pg.citya")
                        .applicationNumber("FAM-APP-1")
                        .applicationStatus("approved")
                        .businessService("family-service")
                        .build(),
                List.of(new RenderedNotice(NotificationRecipient.builder()
                        .userUuid("user-1")
                        .mobileNumber("9999999999")
                        .build(), "Your application was approved")));

        verify(publisher).publish(eq("egov.user.events.create"), argThat(payload -> {
            UserEventRequest request = (UserEventRequest) payload;
            assertEquals(1, request.getEvents().size());
            assertNotNull(request.getEvents().get(0).getActions());
            assertEquals("https://upyog.example.org/family/FAM-APP-1/view?tenant=pg.citya",
                    request.getEvents().get(0).getActions().getActionUrls().get(0).getActionUrl());
            return true;
        }));
    }

    @Test
    void omitsActionsWhenStatusIsNotViewable() {
        channel.dispatch(NotificationContext.builder()
                        .tenantId("pg.citya")
                        .applicationNumber("FAM-APP-1")
                        .applicationStatus("REJECTED")
                        .build(),
                List.of(new RenderedNotice(NotificationRecipient.builder().userUuid("user-1").build(), "Rejected")));

        verify(publisher).publish(eq("egov.user.events.create"), argThat(payload -> {
            UserEventRequest request = (UserEventRequest) payload;
            assertNull(request.getEvents().get(0).getActions());
            return true;
        }));
    }

    @Test
    void keepsAbsoluteActionUrlsUntouched() {
        settings.setViewApplicationLink("https://portal.gov.in/family/view");
        channel.dispatch(NotificationContext.builder()
                        .tenantId("pg.citya")
                        .applicationNumber("FAM-APP-1")
                        .applicationStatus("APPROVED")
                        .build(),
                List.of(new RenderedNotice(NotificationRecipient.builder().userUuid("user-1").build(), "Approved")));

        verify(publisher).publish(eq("egov.user.events.create"), argThat(payload -> {
            UserEventRequest request = (UserEventRequest) payload;
            assertEquals("https://portal.gov.in/family/view",
                    request.getEvents().get(0).getActions().getActionUrls().get(0).getActionUrl());
            return true;
        }));
    }
}