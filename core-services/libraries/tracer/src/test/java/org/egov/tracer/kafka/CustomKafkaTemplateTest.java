package org.egov.tracer.kafka;

import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.apache.kafka.common.TopicPartition;
import org.egov.tracer.model.CustomException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;

import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CustomKafkaTemplateTest {

    @Mock
    private KafkaTemplate<String, String> kafkaTemplate;

    @Test
    void sendWithKeyReturnsResultOnSuccess() {
        ProducerRecord<String, String> record = new ProducerRecord<>("topic", "key", "value");
        RecordMetadata metadata = new RecordMetadata(new TopicPartition("topic", 0), 0, 0, 0, 0, 0);
        SendResult<String, String> sendResult = new SendResult<>(record, metadata);
        when(kafkaTemplate.send(eq("topic"), eq("key"), eq("value")))
                .thenReturn(CompletableFuture.completedFuture(sendResult));
        CustomKafkaTemplate<String, String> template = new CustomKafkaTemplate<>(kafkaTemplate);
        assertEquals(sendResult, template.send("topic", "key", "value"));
    }

    @Test
    void sendReturnsResultOnSuccess() {
        ProducerRecord<String, String> record = new ProducerRecord<>("topic", "value");
        RecordMetadata metadata = new RecordMetadata(new TopicPartition("topic", 0), 0, 0, 0, 0, 0);
        SendResult<String, String> sendResult = new SendResult<>(record, metadata);
        when(kafkaTemplate.send(eq("topic"), eq("value"))).thenReturn(CompletableFuture.completedFuture(sendResult));

        CustomKafkaTemplate<String, String> template = new CustomKafkaTemplate<>(kafkaTemplate);
        assertEquals(sendResult, template.send("topic", "value"));
    }

    @Test
    void sendWithKeyAndPartitionDelegatesToKafkaTemplate() {
        ProducerRecord<String, String> record = new ProducerRecord<>("topic", 2, "key", "value");
        RecordMetadata metadata = new RecordMetadata(new TopicPartition("topic", 2), 0, 0, 0, 0, 0);
        SendResult<String, String> sendResult = new SendResult<>(record, metadata);
        when(kafkaTemplate.send(eq("topic"), eq(2), eq("key"), eq("value")))
                .thenReturn(CompletableFuture.completedFuture(sendResult));
        CustomKafkaTemplate<String, String> template = new CustomKafkaTemplate<>(kafkaTemplate);
        assertEquals(sendResult, template.send("topic", "key", 2, "value"));
    }

    @Test
    void sendThrowsCustomExceptionOnFailure() {
        CompletableFuture<SendResult<String, String>> failed = new CompletableFuture<>();
        failed.completeExceptionally(new RuntimeException("kafka down"));
        when(kafkaTemplate.send(anyString(), any())).thenReturn(failed);

        CustomKafkaTemplate<String, String> template = new CustomKafkaTemplate<>(kafkaTemplate);
        assertThrows(CustomException.class, () -> template.send("topic", "value"));
    }
}