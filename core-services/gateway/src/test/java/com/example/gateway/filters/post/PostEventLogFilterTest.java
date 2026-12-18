package com.example.gateway.filters.post;

import com.example.gateway.utils.EventLoggerUtil;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.stubbing.Answer;
import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.factory.rewrite.ModifyResponseBodyGatewayFilterFactory;
import org.springframework.cloud.gateway.filter.factory.rewrite.RewriteFunction;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PostEventLogFilterTest {

    @Mock
    private EventLoggerUtil eventLoggerUtil;
    @Mock
    private GatewayFilterChain chain;

    @Test
    void filter_rewriteFunction_logsWhenEnabled() {
        ModifyResponseBodyGatewayFilterFactory factory = mock(ModifyResponseBodyGatewayFilterFactory.class);
        AtomicReference<ModifyResponseBodyGatewayFilterFactory.Config> configRef = new AtomicReference<>();
        when(factory.apply(any(ModifyResponseBodyGatewayFilterFactory.Config.class)))
                .thenAnswer((Answer<GatewayFilter>) invocation -> {
                    configRef.set(invocation.getArgument(0));
                    return (exchange, chain1) -> Mono.empty();
                });

        PostEventLogFilter filter = new PostEventLogFilter(eventLoggerUtil, factory);
        ReflectionTestUtils.setField(filter, "eventLogEnabled", true);
        ReflectionTestUtils.setField(filter, "eventLogSuccessTopic", "events-topic");
        ReflectionTestUtils.setField(filter, "urlsWhiteList", List.of());

        ServerWebExchange exchange = mock(ServerWebExchange.class);
        org.springframework.http.server.reactive.ServerHttpRequest request =
                mock(org.springframework.http.server.reactive.ServerHttpRequest.class);
        when(exchange.getRequest()).thenReturn(request);
        when(request.getURI()).thenReturn(java.net.URI.create("http://localhost/billing"));
        StepVerifier.create(filter.filter(exchange, chain)).verifyComplete();

        @SuppressWarnings("unchecked")
        RewriteFunction<Map<String, Object>, Map<String, Object>> rewriteFunction =
                (RewriteFunction<Map<String, Object>, Map<String, Object>>) configRef.get().getRewriteFunction();
        Map<String, Object> body = Map.of("result", "ok");
        StepVerifier.create(Mono.from(rewriteFunction.apply(exchange, body))).expectNext(body).verifyComplete();
        verify(eventLoggerUtil).logCurrentRequest(eq(exchange), eq(body), eq("events-topic"));
    }

    @Test
    void filter_rewriteFunction_skipsWhenUrlNotWhitelisted() {
        ModifyResponseBodyGatewayFilterFactory factory = mock(ModifyResponseBodyGatewayFilterFactory.class);
        AtomicReference<ModifyResponseBodyGatewayFilterFactory.Config> configRef = new AtomicReference<>();
        when(factory.apply(any(ModifyResponseBodyGatewayFilterFactory.Config.class)))
                .thenAnswer((Answer<GatewayFilter>) invocation -> {
                    configRef.set(invocation.getArgument(0));
                    return (exchange, chain1) -> Mono.empty();
                });

        PostEventLogFilter filter = new PostEventLogFilter(eventLoggerUtil, factory);
        ReflectionTestUtils.setField(filter, "eventLogEnabled", true);
        ReflectionTestUtils.setField(filter, "eventLogSuccessTopic", "events-topic");
        ReflectionTestUtils.setField(filter, "urlsWhiteList", List.of("http://other-host"));

        ServerWebExchange exchange = mock(ServerWebExchange.class);
        org.springframework.http.server.reactive.ServerHttpRequest request =
                mock(org.springframework.http.server.reactive.ServerHttpRequest.class);
        when(exchange.getRequest()).thenReturn(request);
        when(request.getURI()).thenReturn(java.net.URI.create("http://localhost/billing"));

        StepVerifier.create(filter.filter(exchange, mock(GatewayFilterChain.class))).verifyComplete();

        @SuppressWarnings("unchecked")
        RewriteFunction<Map<String, Object>, Map<String, Object>> rewriteFunction =
                (RewriteFunction<Map<String, Object>, Map<String, Object>>) configRef.get().getRewriteFunction();
        StepVerifier.create(Mono.from(rewriteFunction.apply(exchange, Map.of()))).expectNextCount(1).verifyComplete();
        verify(eventLoggerUtil, never()).logCurrentRequest(any(), any(), any());
    }
}