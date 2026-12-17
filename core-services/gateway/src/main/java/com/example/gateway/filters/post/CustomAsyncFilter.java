package com.example.gateway.filters.post;

import com.example.gateway.model.CustomAsyncRequest;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.io.IOException;
import java.util.List;
import java.util.Map;

@Slf4j
@Component
public class CustomAsyncFilter implements GlobalFilter, Ordered {

  @Value("#{'${egov.custom.async.uris}'.split(',')}")
    private List<String> sourceUri;

    @Value("${egov.custom.async.filter.topic}")
    private String topic;

    private final ObjectMapper objectMapper;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    public CustomAsyncFilter(ObjectMapper objectMapper, KafkaTemplate<String, Object> kafkaTemplate) {
        this.objectMapper = objectMapper;
        this.kafkaTemplate = kafkaTemplate;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {

        log.info("Executing CustomAsyncFilter");
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> requestBody = (Map<String, Object>) exchange.getAttributes()
                    .get("ORIGINAL_REQUEST_BODY");

            CustomAsyncRequest customAsyncRequest = CustomAsyncRequest.builder()
                    .sourceUri(exchange.getRequest().getURI().toString())
                    .queryParamMap(exchange.getRequest().getQueryParams())
                    .request(requestBody)
                    .build();

            log.info("CustomAsyncFilter Topic:{}", topic);
            log.info("customAsyncRequest body:{}", customAsyncRequest);

            kafkaTemplate.send(topic, customAsyncRequest);

        } catch (Exception ex) {
            log.error("Exception while sending async request to kafka topic: {}", ex.getMessage());
        }

        return chain.filter(exchange);
    }

    private Map<String, Object> jsonToMap(String json) {
        if (json == null) {
            return null;
        }
        try {
            return new ObjectMapper().readValue(json, new TypeReference<Map<String, Object>>() {
            });
        } catch (IOException e) {
            log.error("IO exception while converting json to map: {}", e.getMessage());
        }
        return null;
    }

    @Override
    public int getOrder() {
        return Ordered.LOWEST_PRECEDENCE-2;
    }
}