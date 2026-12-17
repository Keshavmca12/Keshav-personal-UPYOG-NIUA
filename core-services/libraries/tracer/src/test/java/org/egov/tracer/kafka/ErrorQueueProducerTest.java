package org.egov.tracer.kafka;

import org.apache.kafka.common.errors.SerializationException;
import org.egov.tracer.config.ObjectMapperFactory;
import org.egov.tracer.config.TracerProperties;
import org.egov.tracer.model.ErrorDetailDTO;
import org.egov.tracer.model.ErrorQueueContract;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.kafka.core.KafkaTemplate;

import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ErrorQueueProducerTest {

    @Mock
    private KafkaTemplate<String, Object> kafkaTemplate;

    private ErrorQueueProducer producer;

    @BeforeEach
    void setUp() {
        TracerProperties properties = new TracerProperties();
        properties.setErrorsTopic("errors-topic");
        properties.setErrorDetailsTopic("error-details-topic");
        ObjectMapperFactory factory = new ObjectMapperFactory(properties, new StandardEnvironment());
        producer = new ErrorQueueProducer(kafkaTemplate, properties, factory);
    }

    @Test
    void sendMessageUsesConfiguredTopic() {
        producer.sendMessage(ErrorQueueContract.builder().id("1").build());
        verify(kafkaTemplate).send(eq("errors-topic"), any());
    }

    @Test
    void sendMessageFallsBackToStringOnSerializationException() {
        when(kafkaTemplate.send(eq("errors-topic"), any(ErrorQueueContract.class)))
                .thenThrow(new SerializationException("bad"));
        producer.sendMessage(ErrorQueueContract.builder().id("1").build());
        verify(kafkaTemplate, times(2)).send(eq("errors-topic"), any());
    }

    @Test
    void sendErrorDetailsPublishesList() {
        producer.sendErrorDetails(List.of(new ErrorDetailDTO()));
        verify(kafkaTemplate).send(eq("error-details-topic"), anyList());
    }
}