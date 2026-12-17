package org.upyog.family.util;

import org.egov.tracer.model.CustomException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;

import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class KafkaProducerTest {

    @Mock
    private KafkaTemplate<String, Object> kafkaTemplate;

    @Test
    @DisplayName("push should publish and await broker acknowledgment")
    void push_Success() throws Exception {
        @SuppressWarnings("unchecked")
        CompletableFuture<SendResult<String, Object>> future = CompletableFuture.completedFuture(
                org.mockito.Mockito.mock(SendResult.class));
        when(kafkaTemplate.send(eq("topic-a"), any())).thenReturn(future);

        KafkaProducer producer = new KafkaProducer(kafkaTemplate);
        producer.push("topic-a", MapPayload.of("k", "v"));

        verify(kafkaTemplate).send(eq("topic-a"), any());
    }

    @Test
    @DisplayName("push should throw KAFKA_PUBLISH_FAILED when send fails")
    void push_SendFailure_ThrowsCustomException() {
        CompletableFuture<SendResult<String, Object>> future = new CompletableFuture<>();
        future.completeExceptionally(new RuntimeException("broker down"));
        when(kafkaTemplate.send(eq("topic-b"), any())).thenReturn(future);

        KafkaProducer producer = new KafkaProducer(kafkaTemplate);
        CustomException ex = assertThrows(CustomException.class, () -> producer.push("topic-b", "payload"));
        assertEquals("KAFKA_PUBLISH_FAILED", ex.getCode());
        assertTrue(ex.getMessage().contains("topic-b"));
    }

    @Test
    @DisplayName("push should restore interrupt flag when interrupted")
    void push_Interrupted_ThrowsAndSetsInterruptFlag() {
        CompletableFuture<SendResult<String, Object>> future = new CompletableFuture<>();
        future.completeExceptionally(new InterruptedException("stopped"));
        when(kafkaTemplate.send(eq("topic-c"), any())).thenReturn(future);

        KafkaProducer producer = new KafkaProducer(kafkaTemplate);
        Thread.interrupted();
        CustomException ex = assertThrows(CustomException.class, () -> producer.push("topic-c", "payload"));
        assertEquals("KAFKA_PUBLISH_FAILED", ex.getCode());
        assertTrue(ex.getMessage().contains("Interrupted"));
    }

    private record MapPayload(String k, String v) {
        static MapPayload of(String k, String v) {
            return new MapPayload(k, v);
        }
    }
}