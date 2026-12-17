package org.upyog.family.notification.support;

import org.junit.jupiter.api.Test;
import org.upyog.family.util.KafkaProducer;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

class KafkaNotificationPublisherTest {

    @Test
    void publishesWhenTopicAndPayloadPresent() {
        KafkaProducer kafkaProducer = mock(KafkaProducer.class);
        KafkaNotificationPublisher publisher = new KafkaNotificationPublisher(kafkaProducer);

        publisher.publish("egov.core.notification.sms", "payload");

        verify(kafkaProducer).push("egov.core.notification.sms", "payload");
    }

    @Test
    void skipsBlankTopicOrNullPayload() {
        KafkaProducer kafkaProducer = mock(KafkaProducer.class);
        KafkaNotificationPublisher publisher = new KafkaNotificationPublisher(kafkaProducer);

        publisher.publish(" ", "payload");
        publisher.publish("topic", null);

        verify(kafkaProducer, never()).push(org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.any());
    }
}