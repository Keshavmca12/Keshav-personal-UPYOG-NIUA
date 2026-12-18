package com.example.gateway.utils;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.egov.tracer.model.CustomException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.gateway.support.NotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class ExceptionUtils {

    private static final Logger LOGGER = LoggerFactory.getLogger(ExceptionUtils.class);
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    private static final String INVALID_ACCESS_TOKEN = "InvalidAccessTokenException";

    private ExceptionUtils() {
    }

    public static Mono<Void> raiseErrorFilterException(ServerWebExchange exchange, Throwable e) {
        try {
            if (e == null) {
                return handleNullCause(exchange);
            }
            return handleThrowable(exchange, unwrapNestedGatewayExceptions(e));
        } catch (Exception e1) {
            LOGGER.error("Exception while raising error filter exception: {}", e1.getMessage());
        }
        return null;
    }

    private static Throwable unwrapNestedGatewayExceptions(Throwable e) {
        Throwable current = e;
        while ((current instanceof NotFoundException || current instanceof ResponseStatusException)
                && current.getCause() != null) {
            current = current.getCause();
        }
        return current;
    }

    private static Mono<Void> handleNullCause(ServerWebExchange exchange) throws JsonProcessingException {
        HttpStatus status = (HttpStatus) exchange.getResponse().getStatusCode();
        if (status == HttpStatus.NOT_FOUND) {
            return setExceptionBody(exchange, HttpStatus.NOT_FOUND,
                    getErrorInfoObject("ResourceNotFoundException",
                            "The resource - " + exchange.getRequest().getPath() + " not found", null));
        }
        if (status == HttpStatus.BAD_REQUEST) {
            String existingResponse = exchange.getResponse().toString();
            if (existingResponse != null && existingResponse.contains(INVALID_ACCESS_TOKEN)) {
                return setExceptionBody(exchange, HttpStatus.UNAUTHORIZED, existingResponse);
            }
        }
        return null;
    }

    private static Mono<Void> handleThrowable(ServerWebExchange exchange, Throwable e) throws JsonProcessingException {
        String exceptionName = e.getClass().getSimpleName();
        String exceptionMessage = e.getMessage();

        if (isBackendUnreachable(exceptionName)) {
            return setExceptionBody(exchange, HttpStatus.BAD_GATEWAY,
                    getErrorInfoObject(exceptionName, "The backend service is unreachable", null));
        }
        if ("NullPointerException".equalsIgnoreCase(exceptionName)) {
            return setExceptionBody(exchange, HttpStatus.INTERNAL_SERVER_ERROR,
                    getErrorInfoObject(exceptionName, exceptionMessage, exceptionMessage));
        }
        if (e instanceof HttpClientErrorException httpError) {
            return handleHttpClientError(exchange, httpError);
        }
        if (INVALID_ACCESS_TOKEN.equalsIgnoreCase(exceptionName)) {
            return setExceptionBody(exchange, HttpStatus.UNAUTHORIZED,
                    getErrorInfoObject(exceptionName, exceptionMessage, exceptionMessage));
        }
        if ("RateLimitExceededException".equalsIgnoreCase(exceptionName)) {
            return setExceptionBody(exchange, HttpStatus.TOO_MANY_REQUESTS,
                    getErrorInfoObject(exceptionName, "Rate limit exceeded", null));
        }
        if ("JsonParseException".equalsIgnoreCase(exceptionName)) {
            return setExceptionBody(exchange, HttpStatus.BAD_REQUEST,
                    getErrorInfoObject(exceptionName, "Bad request", null));
        }
        if (e instanceof CustomException) {
            return setExceptionBody(exchange, HttpStatus.UNAUTHORIZED,
                    getErrorInfoObject(exceptionName, exceptionMessage, exceptionMessage));
        }
        return setExceptionBody(exchange, HttpStatus.INTERNAL_SERVER_ERROR,
                getErrorInfoObject(exceptionName, exceptionMessage, exceptionMessage));
    }

    private static boolean isBackendUnreachable(String exceptionName) {
        return "HttpHostConnectException".equalsIgnoreCase(exceptionName)
                || "ResourceAccessException".equalsIgnoreCase(exceptionName);
    }

    private static Mono<Void> handleHttpClientError(ServerWebExchange exchange, HttpClientErrorException e)
            throws JsonProcessingException {
        String existingResponse = e.getResponseBodyAsString();
        if (existingResponse.contains(INVALID_ACCESS_TOKEN)) {
            return setExceptionBody(exchange, HttpStatus.UNAUTHORIZED, existingResponse);
        }
        return setExceptionBody(exchange, (HttpStatus) e.getStatusCode(), existingResponse);
    }

    private static Mono<Void> setExceptionBody(ServerWebExchange exchange, HttpStatus status, Object body)
            throws JsonProcessingException {
        exchange.getResponse().setStatusCode(status);
        return exchange.getResponse().writeWith(Mono.just(exchange.getResponse()
                .bufferFactory().wrap(getObjectJsonString(body).getBytes())));
    }

    private static String getObjectJsonString(Object obj) throws JsonProcessingException {
        return OBJECT_MAPPER.writeValueAsString(obj);
    }

    private static HashMap<String, Object> getErrorInfoObject(String code, String message, String description) {
        String errorTemplate = """
                {
                    "ResponseInfo": null,
                    "Errors": [
                        {
                            "code": "Exception",
                            "message": null,
                            "description": null,
                            "params": null
                        }
                    ]
                }""";
        try {
            HashMap<String, Object> errorInfo = OBJECT_MAPPER.readValue(errorTemplate,
                    new TypeReference<HashMap<String, Object>>() {
                    });
            HashMap<String, Object> error = (HashMap<String, Object>) ((List<Object>) errorInfo.get("Errors")).get(0);
            error.put("code", code);
            error.put("message", message);
            error.put("description", description);
            return errorInfo;
        } catch (IOException ex) {
            LOGGER.error("IO Exception while getting errorInfo object: {}", ex.getMessage());
        }
        return new HashMap<>();
    }

}