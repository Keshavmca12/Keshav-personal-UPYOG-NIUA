package org.egov.nationaldashboardingest.producer;

import org.egov.tracer.kafka.CustomKafkaTemplate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class ProducerTest {

    @Mock
    private CustomKafkaTemplate<String, Object> kafkaTemplate;

    @InjectMocks
    private Producer producer;

    @Test
    void pushWithoutKey() {
        producer.push("topic-a", "payload");
        verify(kafkaTemplate).send("topic-a", "payload");
    }

    @Test
    void pushWithKey() {
        producer.push("topic-a", "key-1", "payload");
        verify(kafkaTemplate).send("topic-a", "key-1", "payload");
    }
}