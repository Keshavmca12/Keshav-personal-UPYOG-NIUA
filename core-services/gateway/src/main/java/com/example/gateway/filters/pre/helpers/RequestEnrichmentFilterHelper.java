package com.example.gateway.filters.pre.helpers;

import com.example.gateway.utils.CommonUtils;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.egov.common.contract.request.RequestInfo;
import org.egov.common.contract.request.User;
import org.egov.common.utils.MultiStateInstanceUtil;
import org.egov.tracer.model.CustomException;
import org.reactivestreams.Publisher;
import org.springframework.cloud.gateway.filter.factory.rewrite.RewriteFunction;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.Map;
import java.util.Objects;

import static com.example.gateway.constants.GatewayConstants.*;
import static com.example.gateway.utils.CommonUtils.isRequestBodyCompatible;

@Slf4j
@Component
public class RequestEnrichmentFilterHelper implements RewriteFunction<Map<String, Object>, Map<String, Object>> {

    private static final String FAILED_TO_ENRICH_REQUEST_BODY_MESSAGE = "Failed to enrich request body";
    private static final String SKIPPED_BODY_ENRICHMENT_DUE_TO_NO_KNOWN_FIELD_MESSAGE =
            "Skipped enriching request body since request info field is not present.";
    private static final String BODY_ENRICHED_MESSAGE = "Enriched request payload.";
    private static final String ADDED_USER_INFO_TO_HEADER_MESSAGE = "Adding user info to header.";
    private static final String USER_INFO_HEADER_NAME = "x-user-info";
    private static final String PASS_THROUGH_GATEWAY_HEADER_NAME = "x-pass-through-gateway";
    private static final String PASS_THROUGH_GATEWAY_HEADER_VALUE = "true";

    private final MultiStateInstanceUtil centralInstanceUtil;
    private final CommonUtils commonUtils;
    private final ObjectMapper objectMapper;

    public RequestEnrichmentFilterHelper(MultiStateInstanceUtil centralInstanceUtil, CommonUtils commonUtils, ObjectMapper objectMapper) {
        this.centralInstanceUtil = centralInstanceUtil;
        this.commonUtils = commonUtils;
        this.objectMapper = objectMapper;
    }

    @Override
    public Publisher<Map<String, Object>> apply(ServerWebExchange exchange, Map<String, Object> body) {
        modifyRequestBody(exchange, body);
        addRequestHeaders(exchange, body);

        if (body != null) {
            exchange.getAttributes().put("ORIGINAL_REQUEST_BODY", body);
        }
        if (Objects.isNull(body)) {
            return Mono.empty();
        }
        return Mono.just(body);
    }

    private void addRequestHeaders(ServerWebExchange exchange, Map<String, Object> body) {
        addCorrelationIdHeader(exchange);
        addUserInfoHeader(exchange, body);
        addPassThroughGatewayHeader(exchange);
    }

    private void addCorrelationIdHeader(ServerWebExchange exchange) {
        String correlationId = (String) exchange.getAttributes().get(CORRELATION_ID_KEY);
        String tenantId = (String) exchange.getAttributes().get(TENANTID_MDC);

        exchange.getRequest().mutate()
                .headers(httpHeaders -> {
                    httpHeaders.add(CORRELATION_ID_HEADER_NAME, correlationId);
                    if (centralInstanceUtil.getIsEnvironmentCentralInstance()) {
                        httpHeaders.add(REQUEST_TENANT_ID_KEY, tenantId);
                    }
                });
    }

    private void addUserInfoHeader(ServerWebExchange exchange, Map<String, Object> body) {
        if (isUserInfoPresent(body) && !isRequestBodyCompatible(exchange.getRequest())) {
            User user = getUser(body);
            exchange.getRequest().mutate().headers(httpHeaders -> {
                try {
                    httpHeaders.add(USER_INFO_HEADER_NAME, objectMapper.writeValueAsString(user));
                } catch (JsonProcessingException e) {
                    throw new CustomException("USER_SERIALIZATION_FAILED", "Failed to serialize user");
                }
            });
            log.info(ADDED_USER_INFO_TO_HEADER_MESSAGE);
        }
    }

    private User getUser(Map<String, Object> body) {
        RequestInfo requestInfo = objectMapper.convertValue(body.get(REQUEST_INFO_FIELD_NAME_PASCAL_CASE), RequestInfo.class);
        return requestInfo.getUserInfo();
    }

    private void addPassThroughGatewayHeader(ServerWebExchange exchange) {
        exchange.getRequest().mutate().headers(httpHeaders ->
            httpHeaders.add(PASS_THROUGH_GATEWAY_HEADER_NAME, PASS_THROUGH_GATEWAY_HEADER_VALUE));
    }

    private boolean isUserInfoPresent(Map<String, Object> body) {
        if (Objects.isNull(body) || Objects.isNull(body.get(REQUEST_INFO_FIELD_NAME_PASCAL_CASE))) {
            return false;
        }
        RequestInfo requestInfo = objectMapper.convertValue(body.get(REQUEST_INFO_FIELD_NAME_PASCAL_CASE), RequestInfo.class);
        return requestInfo.getUserInfo() != null;
    }

    private void modifyRequestBody(ServerWebExchange exchange, Map<String, Object> body) {
        if (!isRequestBodyCompatible(exchange.getRequest())) {
            return;
        }
        try {
            enrichRequestBody(exchange, body);
        } catch (JsonProcessingException e) {
            log.error(FAILED_TO_ENRICH_REQUEST_BODY_MESSAGE, e);
            throw new CustomException("FAILED_TO_ENRICH_REQUEST_BODY", e.getMessage());
        }
    }

    private void enrichRequestBody(ServerWebExchange exchange, Map<String, Object> body) throws JsonProcessingException {
        if (Objects.isNull(body)) {
            log.info(SKIPPED_BODY_ENRICHMENT_DUE_TO_NO_KNOWN_FIELD_MESSAGE);
            return;
        }
        String fieldName = REQUEST_INFO_FIELD_NAME_PASCAL_CASE;
        if (!body.containsKey(fieldName)) {
            if (body.containsKey(REQUEST_INFO_FIELD_NAME_CAMEL_CASE)) {
                fieldName = REQUEST_INFO_FIELD_NAME_CAMEL_CASE;
            } else {
                log.info(SKIPPED_BODY_ENRICHMENT_DUE_TO_NO_KNOWN_FIELD_MESSAGE);
                return;
            }
        }
        RequestInfo requestInfo = objectMapper.convertValue(body.get(fieldName), RequestInfo.class);
        requestInfo.setCorrelationId((String) exchange.getAttributes().get(CORRELATION_ID_KEY));
        body.put(fieldName, requestInfo);
        log.info(BODY_ENRICHED_MESSAGE);
    }
}