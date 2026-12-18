package com.example.gateway.filters;

import com.example.gateway.config.ApplicationProperties;
import com.example.gateway.filters.error.ErrorFilter;
import com.example.gateway.filters.post.CustomAsyncFilter;
import com.example.gateway.filters.post.PostEventLogFilter;
import com.example.gateway.filters.post.PostHookFilter;
import com.example.gateway.filters.post.ResponseEnhancementFilter;
import com.example.gateway.filters.pre.AuthFilter;
import com.example.gateway.filters.pre.AuthPreCheckFilter;
import com.example.gateway.filters.pre.CorrelationIdFilter;
import com.example.gateway.filters.pre.PreHookFilter;
import com.example.gateway.filters.pre.RbacFilter;
import com.example.gateway.filters.pre.RbacPreCheckFilter;
import com.example.gateway.filters.pre.RequestEnrichmentFilter;
import com.example.gateway.filters.pre.RequestStartTimeFilter;
import com.example.gateway.filters.pre.helpers.AuthCheckFilterHelper;
import com.example.gateway.filters.pre.helpers.AuthPreCheckFilterHelper;
import com.example.gateway.filters.pre.helpers.CorrelationIdFilterHelper;
import com.example.gateway.filters.pre.helpers.PreHookFilterHelper;
import com.example.gateway.filters.pre.helpers.RbacFilterHelper;
import com.example.gateway.filters.pre.helpers.RequestEnrichmentFilterHelper;
import com.example.gateway.filters.pre.helpers.UpyogMcpGatewayAuthHelper;
import com.example.gateway.ratelimiters.RateLimiterConfiguration;
import com.example.gateway.utils.EventLoggerUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.factory.rewrite.ModifyRequestBodyGatewayFilterFactory;
import org.springframework.cloud.gateway.filter.factory.rewrite.ModifyResponseBodyGatewayFilterFactory;
import org.springframework.cloud.gateway.filter.ratelimit.KeyResolver;
import org.springframework.http.HttpHeaders;
import org.springframework.http.server.RequestPath;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.net.InetSocketAddress;
import java.util.HashMap;
import java.util.List;

import static com.example.gateway.constants.GatewayConstants.AUTH_BOOLEAN_FLAG_NAME;
import static com.example.gateway.constants.GatewayConstants.CORRELATION_ID_KEY;
import static com.example.gateway.constants.GatewayConstants.CURRENT_REQUEST_START_TIME;
import static com.example.gateway.constants.GatewayConstants.RBAC_BOOLEAN_FLAG_NAME;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GatewayFilterUnitTests {

    @Mock
    private GatewayFilterChain chain;

    @Test
    void errorFilter_delegatesToChain() {
        ErrorFilter filter = new ErrorFilter();
        ServerWebExchange exchange = mock(ServerWebExchange.class);
        when(chain.filter(exchange)).thenReturn(Mono.empty());

        StepVerifier.create(filter.filter(exchange, chain)).verifyComplete();
    }

    @Test
    void requestStartTimeFilter_recordsStartTime() {
        RequestStartTimeFilter filter = new RequestStartTimeFilter();
        ServerWebExchange exchange = mock(ServerWebExchange.class);
        HashMap<String, Object> attributes = new HashMap<>();
        when(exchange.getAttributes()).thenReturn(attributes);
        when(chain.filter(exchange)).thenReturn(Mono.empty());

        StepVerifier.create(filter.filter(exchange, chain)).verifyComplete();
        assertThat(attributes).containsKey(CURRENT_REQUEST_START_TIME);
    }

    @Test
    void postHookFilter_passesThrough() {
        PostHookFilter filter = new PostHookFilter();
        ServerWebExchange exchange = mock(ServerWebExchange.class);
        when(chain.filter(exchange)).thenReturn(Mono.empty());

        StepVerifier.create(filter.filter(exchange, chain)).verifyComplete();
    }

    @Test
    void authFilter_skipsWhenAuthFlagFalse() {
        AuthFilter filter = new AuthFilter(mock(ModifyRequestBodyGatewayFilterFactory.class),
                mock(AuthCheckFilterHelper.class), mock(UpyogMcpGatewayAuthHelper.class));
        ServerWebExchange exchange = exchangeWithPath("/service");
        when(exchange.getAttribute(AUTH_BOOLEAN_FLAG_NAME)).thenReturn(Boolean.FALSE);
        when(chain.filter(exchange)).thenReturn(Mono.empty());

        StepVerifier.create(filter.filter(exchange, chain)).verifyComplete();
    }

    @Test
    void rbacFilter_skipsWhenRbacFlagFalse() {
        RbacFilter filter = new RbacFilter(mock(ModifyRequestBodyGatewayFilterFactory.class),
                mock(RbacFilterHelper.class));
        ServerWebExchange exchange = exchangeWithPath("/service");
        when(exchange.getAttribute(RBAC_BOOLEAN_FLAG_NAME)).thenReturn(Boolean.FALSE);
        when(chain.filter(exchange)).thenReturn(Mono.empty());

        StepVerifier.create(filter.filter(exchange, chain)).verifyComplete();
    }

    @Test
    void rbacPreCheckFilter_openEndpointDisablesRbac() {
        ApplicationProperties properties = new ApplicationProperties();
        properties.setOpenEndpointsWhitelist(List.of("/open"));
        properties.setMixedModeEndpointsWhitelist(List.of());
        RbacPreCheckFilter filter = new RbacPreCheckFilter(
                mock(ModifyRequestBodyGatewayFilterFactory.class), List.of(), properties);
        ServerWebExchange exchange = exchangeWithPath("/open");
        HashMap<String, Object> attributes = new HashMap<>();
        when(exchange.getAttributes()).thenReturn(attributes);
        when(chain.filter(exchange)).thenReturn(Mono.empty());

        StepVerifier.create(filter.filter(exchange, chain)).verifyComplete();
        assertThat(attributes).containsEntry(RBAC_BOOLEAN_FLAG_NAME, false);
    }

    @Test
    void authPreCheckFilter_openEndpointSkipsBodyRewrite() {
        ApplicationProperties properties = new ApplicationProperties();
        properties.setOpenEndpointsWhitelist(List.of("/open"));
        properties.setMixedModeEndpointsWhitelist(List.of());
        AuthPreCheckFilter filter = new AuthPreCheckFilter(
                mock(ModifyRequestBodyGatewayFilterFactory.class),
                mock(AuthPreCheckFilterHelper.class), properties);
        ServerWebExchange exchange = exchangeWithPath("/open");
        HashMap<String, Object> attributes = new HashMap<>();
        when(exchange.getAttributes()).thenReturn(attributes);
        when(chain.filter(exchange)).thenReturn(Mono.empty());

        StepVerifier.create(filter.filter(exchange, chain)).verifyComplete();
        assertThat(attributes).containsEntry(AUTH_BOOLEAN_FLAG_NAME, Boolean.FALSE);
    }

    @Test
    void requestEnrichmentFilter_mcpPathSkipsRewrite() {
        RequestEnrichmentFilter filter = new RequestEnrichmentFilter(
                mock(ModifyRequestBodyGatewayFilterFactory.class),
                mock(RequestEnrichmentFilterHelper.class));
        ServerWebExchange exchange = exchangeWithPath("/upyog-mcp-server/tools");
        when(chain.filter(exchange)).thenReturn(Mono.empty());

        StepVerifier.create(filter.filter(exchange, chain)).verifyComplete();
    }

    @Test
    void correlationIdFilter_filestoreBypassesBodyRewrite() {
        CorrelationIdFilter filter = new CorrelationIdFilter(
                mock(ModifyRequestBodyGatewayFilterFactory.class),
                mock(CorrelationIdFilterHelper.class),
                mock(com.example.gateway.filters.pre.helpers.CorrIdFormDataFilterHelper.class));
        ServerWebExchange exchange = exchangeWithPath("/filestore/v1/files");
        when(chain.filter(exchange)).thenReturn(Mono.empty());

        StepVerifier.create(filter.filter(exchange, chain)).verifyComplete();
    }

    @Test
    void responseEnhancementFilter_addsHeaders() {
        ResponseEnhancementFilter filter = new ResponseEnhancementFilter();
        ServerWebExchange exchange = mock(ServerWebExchange.class);
        ServerHttpRequest request = mock(ServerHttpRequest.class);
        org.springframework.http.server.reactive.ServerHttpResponse response =
                mock(org.springframework.http.server.reactive.ServerHttpResponse.class);
        HashMap<String, Object> attributes = new HashMap<>();
        attributes.put(CORRELATION_ID_KEY, "corr-99");
        HttpHeaders responseHeaders = new HttpHeaders();
        when(exchange.getRequest()).thenReturn(request);
        when(exchange.getResponse()).thenReturn(response);
        when(exchange.getAttributes()).thenReturn(attributes);
        when(request.getURI()).thenReturn(java.net.URI.create("http://localhost/test"));
        when(response.getStatusCode()).thenReturn(org.springframework.http.HttpStatus.OK);
        when(response.getHeaders()).thenReturn(responseHeaders);
        when(chain.filter(exchange)).thenReturn(Mono.empty());

        StepVerifier.create(filter.filter(exchange, chain)).verifyComplete();
        assertThat(responseHeaders.getFirst("x-correlation-id")).isEqualTo("corr-99");
    }

    @Test
    void customAsyncFilter_sendsKafkaAndContinues() {
        @SuppressWarnings("unchecked")
        KafkaTemplate<String, Object> kafkaTemplate = mock(KafkaTemplate.class);
        CustomAsyncFilter filter = new CustomAsyncFilter(new ObjectMapper(), kafkaTemplate);
        ServerWebExchange exchange = exchangeWithPath("/user/_logout");
        HashMap<String, Object> attributes = new HashMap<>();
        attributes.put("ORIGINAL_REQUEST_BODY", new HashMap<>());
        when(exchange.getAttributes()).thenReturn(attributes);
        ServerHttpRequest request = exchange.getRequest();
        when(request.getURI()).thenReturn(java.net.URI.create("http://localhost/user/_logout"));
        when(request.getQueryParams()).thenReturn(new org.springframework.util.LinkedMultiValueMap<>());
        lenient().when(kafkaTemplate.send(any(), any())).thenReturn(null);
        when(chain.filter(exchange)).thenReturn(Mono.empty());

        StepVerifier.create(filter.filter(exchange, chain)).verifyComplete();
        verify(kafkaTemplate).send(any(), any());
    }

    @Test
    void postEventLogFilter_whenDisabled_skipsLogging() {
        ModifyResponseBodyGatewayFilterFactory factory = mock(ModifyResponseBodyGatewayFilterFactory.class);
        org.springframework.cloud.gateway.filter.GatewayFilter gatewayFilter =
                (exchange, chain1) -> chain1.filter(exchange);
        when(factory.apply(org.mockito.ArgumentMatchers.<ModifyResponseBodyGatewayFilterFactory.Config>any()))
                .thenReturn(gatewayFilter);
        PostEventLogFilter filter = new PostEventLogFilter(mock(EventLoggerUtil.class), factory);
        org.springframework.test.util.ReflectionTestUtils.setField(filter, "urlsWhiteList", List.of());
        org.springframework.test.util.ReflectionTestUtils.setField(filter, "eventLogEnabled", false);
        org.springframework.test.util.ReflectionTestUtils.setField(filter, "eventLogSuccessTopic", "topic");
        ServerWebExchange exchange = exchangeWithPath("/billing");
        when(exchange.getRequest().getURI()).thenReturn(java.net.URI.create("http://localhost/billing"));
        when(chain.filter(exchange)).thenReturn(Mono.empty());

        StepVerifier.create(filter.filter(exchange, chain)).verifyComplete();
    }

    @Test
    void rateLimiterConfiguration_ipKeyResolver_resolvesHost() {
        RateLimiterConfiguration configuration = new RateLimiterConfiguration(
                mock(ModifyRequestBodyGatewayFilterFactory.class), new ObjectMapper());
        KeyResolver resolver = configuration.ipKeyResolver();
        ServerWebExchange exchange = mock(ServerWebExchange.class);
        ServerHttpRequest request = mock(ServerHttpRequest.class);
        when(exchange.getRequest()).thenReturn(request);
        when(request.getRemoteAddress()).thenReturn(new InetSocketAddress("127.0.0.1", 8080));

        StepVerifier.create(resolver.resolve(exchange)).expectNext("127.0.0.1").verifyComplete();
    }

  @Test
    void preHookFilter_nonJsonContentType_skipsRewrite() {
        PreHookFilter filter = new PreHookFilter(
                mock(ModifyRequestBodyGatewayFilterFactory.class),
                mock(PreHookFilterHelper.class));
        ServerWebExchange exchange = exchangeWithPath("/hook");
        HttpHeaders headers = new HttpHeaders();
        headers.set(HttpHeaders.CONTENT_TYPE, "multipart/form-data");
        when(exchange.getRequest().getHeaders()).thenReturn(headers);
        when(chain.filter(exchange)).thenReturn(Mono.empty());

        StepVerifier.create(filter.filter(exchange, chain)).verifyComplete();
    }

    private static ServerWebExchange exchangeWithPath(String path) {
        ServerWebExchange exchange = mock(ServerWebExchange.class);
        ServerHttpRequest request = mock(ServerHttpRequest.class);
        RequestPath requestPath = mock(RequestPath.class);
        lenient().when(requestPath.value()).thenReturn(path);
        lenient().when(request.getPath()).thenReturn(requestPath);
        lenient().when(request.getHeaders()).thenReturn(new HttpHeaders());
        lenient().when(exchange.getRequest()).thenReturn(request);
        lenient().when(exchange.getAttributes()).thenReturn(new HashMap<>());
        return exchange;
    }
}