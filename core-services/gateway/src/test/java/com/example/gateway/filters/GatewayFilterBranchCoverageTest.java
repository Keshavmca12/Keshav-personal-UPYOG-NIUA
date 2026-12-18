package com.example.gateway.filters;

import com.example.gateway.config.ApplicationProperties;
import com.example.gateway.filters.post.CustomAsyncFilter;
import com.example.gateway.filters.post.PostEventLogFilter;
import com.example.gateway.filters.post.ResponseEnhancementFilter;
import com.example.gateway.filters.pre.AuthFilter;
import com.example.gateway.filters.pre.AuthPreCheckFilter;
import com.example.gateway.filters.pre.CorrelationIdFilter;
import com.example.gateway.filters.pre.PreHookFilter;
import com.example.gateway.filters.pre.RbacFilter;
import com.example.gateway.filters.pre.RequestEnrichmentFilter;
import com.example.gateway.filters.pre.helpers.AuthCheckFilterHelper;
import com.example.gateway.filters.pre.helpers.AuthPreCheckFilterHelper;
import com.example.gateway.filters.pre.helpers.CorrelationIdFilterHelper;
import com.example.gateway.filters.pre.helpers.CorrIdFormDataFilterHelper;
import com.example.gateway.filters.pre.helpers.PreHookFilterHelper;
import com.example.gateway.filters.pre.helpers.RbacFilterHelper;
import com.example.gateway.filters.pre.helpers.RequestEnrichmentFilterHelper;
import com.example.gateway.filters.pre.helpers.UpyogMcpGatewayAuthHelper;
import com.example.gateway.ratelimiters.RateLimiterConfiguration;
import com.example.gateway.utils.EventLoggerUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.factory.rewrite.ModifyRequestBodyGatewayFilterFactory;
import org.springframework.cloud.gateway.filter.factory.rewrite.ModifyResponseBodyGatewayFilterFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.server.RequestPath;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.net.InetSocketAddress;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static com.example.gateway.constants.GatewayConstants.AUTH_BOOLEAN_FLAG_NAME;
import static com.example.gateway.constants.GatewayConstants.RBAC_BOOLEAN_FLAG_NAME;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GatewayFilterBranchCoverageTest {

    @Mock
    private GatewayFilterChain chain;

    @BeforeEach
    void stubChain() {
        lenient().when(chain.filter(any(ServerWebExchange.class))).thenReturn(Mono.empty());
    }

    @Test
    void authFilter_mcpPathWithAuth_delegatesToMcpHelper() {
        UpyogMcpGatewayAuthHelper mcpHelper = mock(UpyogMcpGatewayAuthHelper.class);
        AuthFilter filter = new AuthFilter(mock(ModifyRequestBodyGatewayFilterFactory.class),
                mock(AuthCheckFilterHelper.class), mcpHelper);
        ServerWebExchange exchange = exchangeWithPath("/upyog-mcp-server/tools");
        when(exchange.getAttribute(AUTH_BOOLEAN_FLAG_NAME)).thenReturn(Boolean.TRUE);
        when(mcpHelper.authenticateAndForward(exchange, chain)).thenReturn(Mono.empty());

        StepVerifier.create(filter.filter(exchange, chain)).verifyComplete();
        verify(mcpHelper).authenticateAndForward(exchange, chain);
    }

    @Test
    void authFilter_mcpPathWithoutAuth_passesThrough() {
        AuthFilter filter = new AuthFilter(mock(ModifyRequestBodyGatewayFilterFactory.class),
                mock(AuthCheckFilterHelper.class), mock(UpyogMcpGatewayAuthHelper.class));
        ServerWebExchange exchange = exchangeWithPath("/upyog-mcp-server/tools");
        when(exchange.getAttribute(AUTH_BOOLEAN_FLAG_NAME)).thenReturn(Boolean.FALSE);
        when(chain.filter(exchange)).thenReturn(Mono.empty());

        StepVerifier.create(filter.filter(exchange, chain)).verifyComplete();
    }

    @Test
    void authFilter_authEnabledMultipart_skipsBodyRewrite() {
        AuthFilter filter = new AuthFilter(mock(ModifyRequestBodyGatewayFilterFactory.class),
                mock(AuthCheckFilterHelper.class), mock(UpyogMcpGatewayAuthHelper.class));
        ServerWebExchange exchange = exchangeWithPath("/service/_create");
        when(exchange.getAttribute(AUTH_BOOLEAN_FLAG_NAME)).thenReturn(Boolean.TRUE);
        HttpHeaders headers = new HttpHeaders();
        headers.set(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_FORM_URLENCODED_VALUE);
        when(exchange.getRequest().getHeaders()).thenReturn(headers);
        when(chain.filter(exchange)).thenReturn(Mono.empty());

        StepVerifier.create(filter.filter(exchange, chain)).verifyComplete();
    }

    @Test
    void authFilter_authEnabledJson_appliesBodyRewrite() {
        ModifyRequestBodyGatewayFilterFactory factory = mock(ModifyRequestBodyGatewayFilterFactory.class);
        GatewayFilter gatewayFilter = (ex, ch) -> ch.filter(ex);
        when(factory.apply(any(ModifyRequestBodyGatewayFilterFactory.Config.class))).thenReturn(gatewayFilter);
        AuthFilter filter = new AuthFilter(factory, mock(AuthCheckFilterHelper.class), mock(UpyogMcpGatewayAuthHelper.class));
        ServerWebExchange exchange = exchangeWithPath("/service/_create");
        when(exchange.getAttribute(AUTH_BOOLEAN_FLAG_NAME)).thenReturn(Boolean.TRUE);
        HttpHeaders headers = new HttpHeaders();
        headers.set(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE);
        when(exchange.getRequest().getHeaders()).thenReturn(headers);
        when(chain.filter(exchange)).thenReturn(Mono.empty());

        StepVerifier.create(filter.filter(exchange, chain)).verifyComplete();
        verify(factory).apply(any(ModifyRequestBodyGatewayFilterFactory.Config.class));
    }

    @Test
    void rbacFilter_branches() {
        ModifyRequestBodyGatewayFilterFactory factory = mock(ModifyRequestBodyGatewayFilterFactory.class);
        GatewayFilter gatewayFilter = (ex, ch) -> ch.filter(ex);
        when(factory.apply(any(ModifyRequestBodyGatewayFilterFactory.Config.class))).thenReturn(gatewayFilter);
        RbacFilter filter = new RbacFilter(factory, mock(RbacFilterHelper.class));

        ServerWebExchange mcp = exchangeWithPath("/upyog-mcp-server/x");
        when(mcp.getAttribute(RBAC_BOOLEAN_FLAG_NAME)).thenReturn(Boolean.TRUE);
        StepVerifier.create(filter.filter(mcp, chain)).verifyComplete();

        ServerWebExchange mcpSkip = exchangeWithPath("/upyog-mcp-server/x");
        when(mcpSkip.getAttribute(RBAC_BOOLEAN_FLAG_NAME)).thenReturn(Boolean.FALSE);
        when(chain.filter(mcpSkip)).thenReturn(Mono.empty());
        StepVerifier.create(filter.filter(mcpSkip, chain)).verifyComplete();

        ServerWebExchange form = exchangeWithPath("/svc");
        when(form.getAttribute(RBAC_BOOLEAN_FLAG_NAME)).thenReturn(Boolean.TRUE);
        HttpHeaders formHeaders = new HttpHeaders();
        formHeaders.set(HttpHeaders.CONTENT_TYPE, MediaType.MULTIPART_FORM_DATA_VALUE);
        when(form.getRequest().getHeaders()).thenReturn(formHeaders);
        when(chain.filter(form)).thenReturn(Mono.empty());
        StepVerifier.create(filter.filter(form, chain)).verifyComplete();

        ServerWebExchange json = exchangeWithPath("/svc");
        when(json.getAttribute(RBAC_BOOLEAN_FLAG_NAME)).thenReturn(Boolean.TRUE);
        HttpHeaders jsonHeaders = new HttpHeaders();
        jsonHeaders.set(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE);
        when(json.getRequest().getHeaders()).thenReturn(jsonHeaders);
        StepVerifier.create(filter.filter(json, chain)).verifyComplete();
    }

    @Test
    void authPreCheckFilter_mcpAndMultipartBranches() {
        ApplicationProperties properties = new ApplicationProperties();
        properties.setOpenEndpointsWhitelist(List.of("/open"));
        properties.setMixedModeEndpointsWhitelist(List.of());
        AuthPreCheckFilter filter = new AuthPreCheckFilter(
                mock(ModifyRequestBodyGatewayFilterFactory.class),
                mock(AuthPreCheckFilterHelper.class), properties);

        ServerWebExchange mcp = exchangeWithPath("/upyog-mcp-server/mcp");
        Map<String, Object> mcpAttrs = new HashMap<>();
        when(mcp.getAttributes()).thenReturn(mcpAttrs);
        when(chain.filter(mcp)).thenReturn(Mono.empty());
        StepVerifier.create(filter.filter(mcp, chain)).verifyComplete();
        assertThat(mcpAttrs.get(AUTH_BOOLEAN_FLAG_NAME)).isEqualTo(Boolean.TRUE);

        ServerWebExchange multipart = exchangeWithPath("/protected");
        Map<String, Object> multipartAttrs = new HashMap<>();
        when(multipart.getAttributes()).thenReturn(multipartAttrs);
        HttpHeaders multipartHeaders = new HttpHeaders();
        multipartHeaders.set(HttpHeaders.CONTENT_TYPE, MediaType.MULTIPART_FORM_DATA_VALUE);
        when(multipart.getRequest().getHeaders()).thenReturn(multipartHeaders);
        when(chain.filter(multipart)).thenReturn(Mono.empty());
        StepVerifier.create(filter.filter(multipart, chain)).verifyComplete();
        assertThat(multipartAttrs.get(AUTH_BOOLEAN_FLAG_NAME)).isEqualTo(Boolean.TRUE);
    }

    @Test
    void requestEnrichmentFilter_formDataAndJsonBranches() {
        ModifyRequestBodyGatewayFilterFactory factory = mock(ModifyRequestBodyGatewayFilterFactory.class);
        GatewayFilter gatewayFilter = (ex, ch) -> ch.filter(ex);
        when(factory.apply(any(ModifyRequestBodyGatewayFilterFactory.Config.class))).thenReturn(gatewayFilter);
        RequestEnrichmentFilter filter = new RequestEnrichmentFilter(factory, mock(RequestEnrichmentFilterHelper.class));

        ServerWebExchange form = exchangeWithPath("/billing");
        HttpHeaders formHeaders = new HttpHeaders();
        formHeaders.set(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_FORM_URLENCODED_VALUE);
        when(form.getRequest().getHeaders()).thenReturn(formHeaders);
        lenient().when(chain.filter(form)).thenReturn(Mono.empty());
        StepVerifier.create(filter.filter(form, chain)).verifyComplete();

        ServerWebExchange json = exchangeWithPath("/billing");
        HttpHeaders jsonHeaders = new HttpHeaders();
        jsonHeaders.set(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE);
        when(json.getRequest().getHeaders()).thenReturn(jsonHeaders);
        lenient().when(chain.filter(json)).thenReturn(Mono.empty());
        StepVerifier.create(filter.filter(json, chain)).verifyComplete();
    }

    @Test
    void correlationIdFilter_formDataUsesFormHelper() {
        ModifyRequestBodyGatewayFilterFactory factory = mock(ModifyRequestBodyGatewayFilterFactory.class);
        GatewayFilter gatewayFilter = (ex, ch) -> ch.filter(ex);
        when(factory.apply(any(ModifyRequestBodyGatewayFilterFactory.Config.class))).thenReturn(gatewayFilter);
        CorrelationIdFilter filter = new CorrelationIdFilter(factory,
                mock(CorrelationIdFilterHelper.class), mock(CorrIdFormDataFilterHelper.class));

        ServerWebExchange form = exchangeWithPath("/upload");
        HttpHeaders headers = new HttpHeaders();
        headers.set(HttpHeaders.CONTENT_TYPE, MediaType.MULTIPART_FORM_DATA_VALUE);
        when(form.getRequest().getHeaders()).thenReturn(headers);
        StepVerifier.create(filter.filter(form, chain)).verifyComplete();

        ServerWebExchange json = exchangeWithPath("/api");
        HttpHeaders jsonHeaders = new HttpHeaders();
        jsonHeaders.set(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE);
        when(json.getRequest().getHeaders()).thenReturn(jsonHeaders);
        StepVerifier.create(filter.filter(json, chain)).verifyComplete();
    }

    @Test
    void preHookFilter_jsonContentType_appliesRewrite() {
        ModifyRequestBodyGatewayFilterFactory factory = mock(ModifyRequestBodyGatewayFilterFactory.class);
        GatewayFilter gatewayFilter = (ex, ch) -> ch.filter(ex);
        when(factory.apply(any(ModifyRequestBodyGatewayFilterFactory.Config.class))).thenReturn(gatewayFilter);
        PreHookFilter filter = new PreHookFilter(factory, mock(PreHookFilterHelper.class));
        ServerWebExchange exchange = exchangeWithPath("/hook");
        HttpHeaders headers = new HttpHeaders();
        headers.set(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE);
        when(exchange.getRequest().getHeaders()).thenReturn(headers);
        StepVerifier.create(filter.filter(exchange, chain)).verifyComplete();
    }

    @Test
    void responseEnhancementFilter_errorPath_returnsMonoError() {
        ResponseEnhancementFilter filter = new ResponseEnhancementFilter();
        ServerWebExchange exchange = mock(ServerWebExchange.class);
        ServerHttpResponse response = mock(ServerHttpResponse.class);
        when(exchange.getResponse()).thenReturn(response);
        when(response.getStatusCode()).thenThrow(new RuntimeException("boom"));

        StepVerifier.create(filter.filter(exchange, chain)).expectError(RuntimeException.class).verify();
    }

    @Test
    void rateLimiterConfiguration_userKeyResolver_returnsMono() {
        ModifyRequestBodyGatewayFilterFactory factory = mock(ModifyRequestBodyGatewayFilterFactory.class);
        GatewayFilter gatewayFilter = mock(GatewayFilter.class);
        when(gatewayFilter.toString()).thenReturn("resolved-user-key");
        when(factory.apply(any(ModifyRequestBodyGatewayFilterFactory.Config.class))).thenReturn(gatewayFilter);
        RateLimiterConfiguration configuration = new RateLimiterConfiguration(factory, new ObjectMapper());
        StepVerifier.create(configuration.userKeyResolver().resolve(mock(ServerWebExchange.class)))
                .expectNext("resolved-user-key")
                .verifyComplete();
    }

    @Test
    void filterOrderMethods_returnExpectedValues() {
        assertThat(new AuthFilter(mock(ModifyRequestBodyGatewayFilterFactory.class),
                mock(AuthCheckFilterHelper.class), mock(UpyogMcpGatewayAuthHelper.class)).getOrder()).isEqualTo(4);
        assertThat(new RbacFilter(mock(ModifyRequestBodyGatewayFilterFactory.class), mock(RbacFilterHelper.class)).getOrder()).isEqualTo(5);
        assertThat(new RequestEnrichmentFilter(mock(ModifyRequestBodyGatewayFilterFactory.class),
                mock(RequestEnrichmentFilterHelper.class)).getOrder()).isEqualTo(6);
        assertThat(new CorrelationIdFilter(mock(ModifyRequestBodyGatewayFilterFactory.class),
                mock(CorrelationIdFilterHelper.class), mock(CorrIdFormDataFilterHelper.class)).getOrder()).isEqualTo(1);
    }

    private static ServerWebExchange exchangeWithPath(String path) {
        ServerWebExchange exchange = mock(ServerWebExchange.class);
        ServerHttpRequest request = mock(ServerHttpRequest.class);
        RequestPath requestPath = mock(RequestPath.class);
        lenient().when(requestPath.value()).thenReturn(path);
        lenient().when(request.getPath()).thenReturn(requestPath);
        lenient().when(request.getHeaders()).thenReturn(new HttpHeaders());
        lenient().when(request.getRemoteAddress()).thenReturn(new InetSocketAddress("10.0.0.1", 80));
        lenient().when(exchange.getRequest()).thenReturn(request);
        lenient().when(exchange.getAttributes()).thenReturn(new HashMap<>());
        return exchange;
    }
}