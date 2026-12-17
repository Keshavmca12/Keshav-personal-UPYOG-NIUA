package org.egov.tracer;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.listener.MessageListenerContainer;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class KafkaConsumerErrorHandlerTest {

    @Mock
    private ExceptionAdvise exceptionAdvise;

    @Mock
    private MessageListenerContainer container;

    @Test
    void publishesErrorsWhenEnabled() {
        KafkaConsumerErrorHandler handler = new KafkaConsumerErrorHandler(exceptionAdvise);
        ReflectionTestUtils.setField(handler, "sendErrorsToKafka", true);
        ConsumerRecord<String, String> record = new ConsumerRecord<>("topic", 0, 0, "key", "value");
        handler.handleRemaining(new RuntimeException("fail"), List.of(record), null, container);
        verify(exceptionAdvise).sendErrorMessage(any(), any(), eq("topic"), eq(false));
    }

    @Test
    void doesNothingWhenDisabled() {
        KafkaConsumerErrorHandler handler = new KafkaConsumerErrorHandler(exceptionAdvise);
        ReflectionTestUtils.setField(handler, "sendErrorsToKafka", false);
        handler.handleRemaining(new RuntimeException("fail"), List.of(), null, container);
        verifyNoInteractions(exceptionAdvise);
    }
}