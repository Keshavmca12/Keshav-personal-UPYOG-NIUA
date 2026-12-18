package com.example.gateway.filters.post;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class CustomAsyncFilterTest {

    @Test
    void filter_kafkaSendFailure_stillContinuesChain() {
        @SuppressWarnings("unchecked")
        KafkaTemplate<String, Object> kafkaTemplate = mockKafka();
        CustomAsyncFilter filter = new CustomAsyncFilter(new ObjectMapper(), kafkaTemplate);
        ReflectionTestUtils.setField(filter, "topic", "async-topic");
        org.mockito.Mockito.when(kafkaTemplate.send(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any()))
                .thenThrow(new RuntimeException("kafka down"));

        ServerWebExchange exchange = org.mockito.Mockito.mock(ServerWebExchange.class);
        ServerHttpRequest request = org.mockito.Mockito.mock(ServerHttpRequest.class);
        GatewayFilterChain chain = org.mockito.Mockito.mock(GatewayFilterChain.class);
        org.mockito.Mockito.when(exchange.getAttributes()).thenReturn(new java.util.HashMap<>());
        org.mockito.Mockito.when(exchange.getRequest()).thenReturn(request);
        org.mockito.Mockito.when(request.getURI()).thenReturn(java.net.URI.create("http://localhost/user/_logout"));
        org.mockito.Mockito.when(request.getQueryParams()).thenReturn(new org.springframework.util.LinkedMultiValueMap<>());
        org.mockito.Mockito.when(chain.filter(exchange)).thenReturn(Mono.empty());

        StepVerifier.create(filter.filter(exchange, chain)).verifyComplete();
    }

    @Test
    void jsonToMap_parsesJsonAndHandlesInvalidInput() {
        CustomAsyncFilter filter = new CustomAsyncFilter(new ObjectMapper(), mockKafka());

        @SuppressWarnings("unchecked")
        Map<String, Object> parsed = (Map<String, Object>) ReflectionTestUtils.invokeMethod(
                filter, "jsonToMap", "{\"a\":1}");
        assertThat(parsed).containsEntry("a", 1);

        @SuppressWarnings("unchecked")
        Map<String, Object> nullJson = (Map<String, Object>) ReflectionTestUtils.invokeMethod(filter, "jsonToMap", (Object) null);
        assertThat(nullJson).isNull();

        @SuppressWarnings("unchecked")
        Map<String, Object> badJson = (Map<String, Object>) ReflectionTestUtils.invokeMethod(filter, "jsonToMap", "not-json");
        assertThat(badJson).isNull();
    }

    @SuppressWarnings("unchecked")
    private static KafkaTemplate<String, Object> mockKafka() {
        return org.mockito.Mockito.mock(KafkaTemplate.class);
    }
}