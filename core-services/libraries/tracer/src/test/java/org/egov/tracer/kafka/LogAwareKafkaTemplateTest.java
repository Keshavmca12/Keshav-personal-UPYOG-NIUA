package org.egov.tracer.kafka;

import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.apache.kafka.common.TopicPartition;
import org.egov.tracer.config.ObjectMapperFactory;
import org.egov.tracer.config.TracerProperties;
import org.egov.tracer.model.CustomException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;

import java.util.Map;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LogAwareKafkaTemplateTest {

    @Mock
    private KafkaTemplate<String, Map<String, Object>> kafkaTemplate;

    private LogAwareKafkaTemplate<String, Map<String, Object>> template;

    @BeforeEach
    void setUp() {
        TracerProperties properties = new TracerProperties();
        properties.setKafkaMessageLoggingEnabled(true);
        ObjectMapperFactory factory = new ObjectMapperFactory(properties, new StandardEnvironment());
        template = new LogAwareKafkaTemplate<>(properties, kafkaTemplate, factory);
    }

    @Test
    void sendTopicOnlyVariantSucceeds() {
        Map<String, Object> payload = Map.of("a", 1);
        ProducerRecord<String, Map<String, Object>> record = new ProducerRecord<>("topic", payload);
        RecordMetadata metadata = new RecordMetadata(new TopicPartition("topic", 0), 0, 0, 0, 0, 0);
        SendResult<String, Map<String, Object>> sendResult = new SendResult<>(record, metadata);
        when(kafkaTemplate.send(eq("topic"), eq(payload)))
                .thenReturn(CompletableFuture.completedFuture(sendResult));
        assertEquals(sendResult, template.send("topic", payload));
    }

    @Test
    void sendWithKeyPartitionAndValue() {
        Map<String, Object> payload = Map.of("k", "v");
        ProducerRecord<String, Map<String, Object>> record = new ProducerRecord<>("topic", 1, "key", payload);
        RecordMetadata metadata = new RecordMetadata(new TopicPartition("topic", 1), 0, 0, 0, 0, 0);
        SendResult<String, Map<String, Object>> sendResult = new SendResult<>(record, metadata);
        when(kafkaTemplate.send(eq("topic"), eq(1), eq("key"), eq(payload)))
                .thenReturn(CompletableFuture.completedFuture(sendResult));
        assertEquals(sendResult, template.send("topic", "key", 1, payload));
    }

    @Test
    void sendWithTopicAndKeyLogsWithoutBodyWhenDisabled() {
        @SuppressWarnings("unchecked")
        KafkaTemplate<String, Map<String, Object>> quietKafka = mock(KafkaTemplate.class);
        TracerProperties properties = new TracerProperties();
        properties.setKafkaMessageLoggingEnabled(false);
        ObjectMapperFactory factory = new ObjectMapperFactory(properties, new StandardEnvironment());
        LogAwareKafkaTemplate<String, Map<String, Object>> quietTemplate =
                new LogAwareKafkaTemplate<>(properties, quietKafka, factory);
        Map<String, Object> payload = Map.of("k", "v");
        ProducerRecord<String, Map<String, Object>> record = new ProducerRecord<>("topic", "key", payload);
        RecordMetadata metadata = new RecordMetadata(new TopicPartition("topic", 0), 0, 0, 0, 0, 0);
        SendResult<String, Map<String, Object>> sendResult = new SendResult<>(record, metadata);
        when(quietKafka.send(eq("topic"), eq("key"), eq(payload)))
                .thenReturn(CompletableFuture.completedFuture(sendResult));
        assertEquals(sendResult, quietTemplate.send("topic", "key", payload));
    }

    @Test
    void sendFailureWrapsAsCustomException() {
        CompletableFuture<SendResult<String, Map<String, Object>>> failed = new CompletableFuture<>();
        failed.completeExceptionally(new RuntimeException("err"));
        when(kafkaTemplate.send(anyString(), any())).thenReturn(failed);
        assertThrows(CustomException.class, () -> template.send("topic", Map.of()));
    }
}