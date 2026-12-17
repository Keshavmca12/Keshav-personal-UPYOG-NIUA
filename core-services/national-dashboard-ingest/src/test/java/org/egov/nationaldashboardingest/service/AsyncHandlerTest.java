package org.egov.nationaldashboardingest.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.egov.nationaldashboardingest.producer.Producer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class AsyncHandlerTest {

    @Mock
    private Producer producer;

    @InjectMocks
    private AsyncHandler asyncHandler;

    @Test
    void pushDataToKafkaConnector_iteratesRecords() {
        ObjectNode node = new ObjectMapper().createObjectNode().put("a", 1);
        asyncHandler.pushDataToKafkaConnector(Map.of("index-a", List.of(node)));
        verify(producer).push("index-a", node);
    }
}