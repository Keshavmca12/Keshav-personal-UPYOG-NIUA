package com.example.gateway.filters.pre.helpers;

import com.example.gateway.utils.UpyogMcpGatewaySupport;
import com.example.gateway.utils.UserUtils;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.egov.common.contract.request.User;
import org.egov.tracer.model.CustomException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.http.HttpHeaders;
import org.springframework.http.server.RequestPath;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UpyogMcpGatewayAuthHelperTest {

    @Mock
    private UserUtils userUtils;
    @Mock
    private GatewayFilterChain chain;

    private UpyogMcpGatewayAuthHelper helper;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        helper = new UpyogMcpGatewayAuthHelper(userUtils, objectMapper);
    }

    @Test
    void authenticateAndForward_missingToken_throwsUnauthorized() {
        ServerWebExchange exchange = exchangeWithToken(null);

        assertThatThrownBy(() -> helper.authenticateAndForward(exchange, chain))
                .isInstanceOf(CustomException.class);
    }

    @Test
    void authenticateAndForward_validToken_existingAuthTokenHeader_notDuplicated() throws Exception {
        User user = User.builder().uuid("u-0").name("Test").build();
        when(userUtils.getUser("token-abc")).thenReturn(user);
        ServerWebExchange exchange = exchangeWithToken("token-abc");
        exchange.getRequest().getHeaders().set("Auth-Token", "token-abc");
        Map<String, Object> attributes = new HashMap<>();
        when(exchange.getAttributes()).thenReturn(attributes);
        when(chain.filter(any())).thenReturn(Mono.empty());

        StepVerifier.create(helper.authenticateAndForward(exchange, chain)).verifyComplete();
    }

    @Test
    void authenticateAndForward_validToken_forwardsWithHeaders() throws Exception {
        User user = User.builder().uuid("u-1").name("Test").build();
        when(userUtils.getUser("token-abc")).thenReturn(user);
        ServerWebExchange exchange = exchangeWithToken("token-abc");
        Map<String, Object> attributes = new HashMap<>();
        when(exchange.getAttributes()).thenReturn(attributes);
        when(chain.filter(any())).thenReturn(Mono.empty());

        StepVerifier.create(helper.authenticateAndForward(exchange, chain)).verifyComplete();

        verify(chain).filter(any(ServerWebExchange.class));
        assert attributes.containsKey(UpyogMcpGatewaySupport.GATEWAY_REQUEST_INFO_ATTR);
    }

    @Test
    void authenticateAndForward_propagatesCustomException() {
        CustomException fromUserUtils = new CustomException("ERR", "bad token");
        when(userUtils.getUser("bad")).thenThrow(fromUserUtils);
        ServerWebExchange exchange = exchangeWithToken("bad");

        assertThatThrownBy(() -> helper.authenticateAndForward(exchange, chain))
                .isSameAs(fromUserUtils);
    }

    @Test
    void authenticateAndForward_serializationFailureWrapsAsUnauthorized() throws Exception {
        ObjectMapper failingMapper = mock(ObjectMapper.class);
        helper = new UpyogMcpGatewayAuthHelper(userUtils, failingMapper);
        User user = User.builder().uuid("u-2").build();
        when(userUtils.getUser("tok")).thenReturn(user);
        when(failingMapper.writeValueAsString(user)).thenThrow(new RuntimeException("json fail"));
        ServerWebExchange exchange = exchangeWithToken("tok");
        when(exchange.getAttributes()).thenReturn(new HashMap<>());

        assertThatThrownBy(() -> helper.authenticateAndForward(exchange, chain))
                .isInstanceOf(CustomException.class)
                .hasMessageContaining("json fail");
    }

    private static ServerWebExchange exchangeWithToken(String token) {
        ServerWebExchange exchange = mock(ServerWebExchange.class);
        ServerWebExchange.Builder exchangeBuilder = mock(ServerWebExchange.Builder.class);
        ServerHttpRequest request = mock(ServerHttpRequest.class);
        ServerHttpRequest.Builder requestBuilder = mock(ServerHttpRequest.Builder.class);
        RequestPath path = mock(RequestPath.class);
        HttpHeaders headers = new HttpHeaders();
        if (token != null) {
            headers.set("Auth-Token", token);
        }
        lenient().when(path.value()).thenReturn("/upyog-mcp-server/mcp");
        lenient().when(request.getPath()).thenReturn(path);
        lenient().when(request.getHeaders()).thenReturn(headers);
        lenient().when(request.mutate()).thenReturn(requestBuilder);
        lenient().when(requestBuilder.headers(any())).thenReturn(requestBuilder);
        lenient().when(requestBuilder.build()).thenReturn(request);
        lenient().when(exchange.getRequest()).thenReturn(request);
        lenient().when(exchange.mutate()).thenReturn(exchangeBuilder);
        lenient().when(exchangeBuilder.request(any(ServerHttpRequest.class))).thenReturn(exchangeBuilder);
        lenient().when(exchangeBuilder.request(any(java.util.function.Consumer.class))).thenReturn(exchangeBuilder);
        lenient().when(exchangeBuilder.build()).thenReturn(exchange);
        return exchange;
    }
}