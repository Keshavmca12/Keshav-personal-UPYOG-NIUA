package org.egov.tracer.kafka;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.apache.kafka.common.TopicPartition;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.egov.tracer.constants.TracerConstants.CORRELATION_ID_MDC;
import static org.junit.jupiter.api.Assertions.*;

class KafkaTemplateLoggingInterceptorsTest {

    private final KafkaTemplateLoggingInterceptors<String, Map<String, Object>> interceptors =
            new KafkaTemplateLoggingInterceptors<>();

    @Test
    void onConsumeWithDebugEnabledLogsBody() {
        Map<String, Object> payload = Map.of("RequestInfo", Map.of("correlationId", "c2"));
        ConsumerRecord<String, Map<String, Object>> record =
                new ConsumerRecord<>("topic", 0, 0, "key", payload);
        ConsumerRecords<String, Map<String, Object>> records =
                new ConsumerRecords<>(Map.of(new TopicPartition("topic", 0), List.of(record)));
        interceptors.onConsume(records);
    }

    @Test
    void onConsumeSetsCorrelationIdFromRequestInfo() {
        Map<String, Object> requestInfo = Map.of("correlationId", "kafka-corr");
        Map<String, Object> payload = Map.of("RequestInfo", requestInfo);
        ConsumerRecord<String, Map<String, Object>> record =
                new ConsumerRecord<>("topic", 0, 0, "key", payload);
        ConsumerRecords<String, Map<String, Object>> records =
                new ConsumerRecords<>(Map.of(new TopicPartition("topic", 0), List.of(record)));
        interceptors.onConsume(records);
        assertEquals("kafka-corr", MDC.get(CORRELATION_ID_MDC));
    }

    @Test
    void onSendReturnsSameRecord() {
        ProducerRecord<String, Map<String, Object>> record =
                new ProducerRecord<>("topic", Map.of("k", "v"));
        assertSame(record, interceptors.onSend(record));
    }

    @Test
    void onAcknowledgementLogsFailure() {
        RecordMetadata metadata = new RecordMetadata(new TopicPartition("topic", 0), 0, 0, 0, 0, 0);
        interceptors.onAcknowledgement(metadata, new RuntimeException("fail"));
    }

    @Test
    void lifecycleMethodsAreNoOp() {
        interceptors.onCommit(Map.of());
        interceptors.close();
        interceptors.configure(new HashMap<>());
    }
}