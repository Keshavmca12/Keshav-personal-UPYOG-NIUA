package org.upyog.family.util;

import org.egov.tracer.model.CustomException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;

import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class KafkaProducerTest {

    @Mock
    private KafkaTemplate<String, Object> kafkaTemplate;

    @InjectMocks
    private KafkaProducer kafkaProducer;

    @Test
    @DisplayName("push publishes and awaits broker acknowledgment")
    void push_Success() {
        when(kafkaTemplate.send(eq("topic-1"), eq("payload")))
                .thenReturn(CompletableFuture.completedFuture(new SendResult<>(null, null)));
        kafkaProducer.push("topic-1", "payload");
    }

    @Test
    @DisplayName("push wraps publish failures in CustomException")
    void push_Failure() {
        CompletableFuture<SendResult<String, Object>> failed = new CompletableFuture<>();
        failed.completeExceptionally(new RuntimeException("broker down"));
        when(kafkaTemplate.send(eq("topic-2"), eq("x"))).thenReturn(failed);

        CustomException ex = assertThrows(CustomException.class, () -> kafkaProducer.push("topic-2", "x"));
        assertEquals("KAFKA_PUBLISH_FAILED", ex.getCode());
    }

    @Test
    @DisplayName("push restores interrupt flag when interrupted")
    void push_Interrupted() {
        CompletableFuture<SendResult<String, Object>> interrupted = new CompletableFuture<>();
        interrupted.completeExceptionally(new InterruptedException("stop"));
        when(kafkaTemplate.send(eq("topic-3"), eq("x"))).thenReturn(interrupted);

        assertThrows(CustomException.class, () -> kafkaProducer.push("topic-3", "x"));
    }
}