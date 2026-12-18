package com.example.gateway.filters.pre.helpers;

import com.example.gateway.config.ApplicationProperties;
import com.example.gateway.utils.CommonUtils;
import com.example.gateway.utils.UpyogMcpGatewaySupport;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.egov.common.contract.request.RequestInfo;
import org.egov.common.contract.request.Role;
import org.egov.common.contract.request.User;
import org.egov.common.utils.MultiStateInstanceUtil;
import org.egov.tracer.model.CustomException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.server.RequestPath;
import org.springframework.http.server.reactive.ServerHttpRequest;

import java.net.URI;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static com.example.gateway.constants.GatewayConstants.CORRELATION_ID_KEY;
import static com.example.gateway.constants.GatewayConstants.CURRENT_REQUEST_SANITIZED_BODY;
import static com.example.gateway.constants.GatewayConstants.REQUEST_INFO_FIELD_NAME_PASCAL_CASE;
import static com.example.gateway.constants.GatewayConstants.TENANTID_MDC;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.springframework.web.client.RestClientException;

@ExtendWith(MockitoExtension.class)
class RbacFilterHelperTest {

    @Mock
    private ObjectMapper objectMapper;
    @Mock
    private MultiStateInstanceUtil centralInstanceUtil;
    @Mock
    private CommonUtils commonUtils;
    @Mock
    private ApplicationProperties applicationProperties;
    @Mock
    private RestTemplate restTemplate;

    private RbacFilterHelper helper;

    @BeforeEach
    void setUp() {
        helper = new RbacFilterHelper(objectMapper, centralInstanceUtil, commonUtils, applicationProperties, restTemplate);
    }

    @Test
    void apply_authorizedUser_returnsBodyAndStoresSanitizedBody() {
        ServerWebExchange exchange = exchangeFor("/billing-service/bill/v1/_search");
        Map<String, Object> body = new HashMap<>();
        body.put(REQUEST_INFO_FIELD_NAME_PASCAL_CASE, Map.of());
        RequestInfo requestInfo = requestInfoWithUser("user-1", "pb");
        when(objectMapper.convertValue(body.get(REQUEST_INFO_FIELD_NAME_PASCAL_CASE), RequestInfo.class))
                .thenReturn(requestInfo);
        when(centralInstanceUtil.getIsEnvironmentCentralInstance()).thenReturn(false);
        when(commonUtils.validateRequestAndSetRequestTenantId(any(), eq(body))).thenReturn(Set.of("pb"));
        when(applicationProperties.getAuthorizationUrl()).thenReturn("http://access-control/actions/test");
        when(restTemplate.postForEntity(eq("http://access-control/actions/test"), any(), eq(Void.class)))
                .thenReturn(ResponseEntity.ok().build());

        @SuppressWarnings("unchecked")
        Map<String, Object> result = Mono.from(helper.apply(exchange, body)).block();

        assertThat(result).isSameAs(body);
        assertThat(exchange.getAttributes().get(CURRENT_REQUEST_SANITIZED_BODY)).isSameAs(body);
    }

    @Test
    void apply_missingUser_throwsRuntimeException() {
        ServerWebExchange exchange = exchangeFor("/secure");
        Map<String, Object> body = new HashMap<>();
        body.put(REQUEST_INFO_FIELD_NAME_PASCAL_CASE, Map.of());
        RequestInfo requestInfo = RequestInfo.builder().userInfo(null).build();
        when(objectMapper.convertValue(body.get(REQUEST_INFO_FIELD_NAME_PASCAL_CASE), RequestInfo.class))
                .thenReturn(requestInfo);
        when(commonUtils.validateRequestAndSetRequestTenantId(any(), eq(body))).thenReturn(Set.of("pb"));

        assertThatThrownBy(() -> Mono.from(helper.apply(exchange, body)).block())
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("User information not found");
    }

    @Test
    void apply_accessControlReturnsNonOk_returnsUnauthorized() {
        ServerWebExchange exchange = exchangeFor("/secure");
        Map<String, Object> body = new HashMap<>();
        body.put(REQUEST_INFO_FIELD_NAME_PASCAL_CASE, Map.of());
        when(objectMapper.convertValue(body.get(REQUEST_INFO_FIELD_NAME_PASCAL_CASE), RequestInfo.class))
                .thenReturn(requestInfoWithUser("user-2", "pb"));
        when(centralInstanceUtil.getIsEnvironmentCentralInstance()).thenReturn(false);
        when(commonUtils.validateRequestAndSetRequestTenantId(any(), eq(body))).thenReturn(Set.of("pb"));
        when(applicationProperties.getAuthorizationUrl()).thenReturn("http://access-control/actions/test");
        when(restTemplate.postForEntity(any(), any(), eq(Void.class)))
                .thenReturn(ResponseEntity.status(HttpStatus.FORBIDDEN).build());

        assertThatThrownBy(() -> Mono.from(helper.apply(exchange, body)).block())
                .isInstanceOf(CustomException.class)
                .hasMessageContaining("not authorized");
    }

    @Test
    void apply_accessControlThrowsGenericException_returnsUnauthorized() {
        ServerWebExchange exchange = exchangeFor("/secure");
        Map<String, Object> body = new HashMap<>();
        body.put(REQUEST_INFO_FIELD_NAME_PASCAL_CASE, Map.of());
        when(objectMapper.convertValue(body.get(REQUEST_INFO_FIELD_NAME_PASCAL_CASE), RequestInfo.class))
                .thenReturn(requestInfoWithUser("user-3", "pb"));
        when(centralInstanceUtil.getIsEnvironmentCentralInstance()).thenReturn(false);
        when(commonUtils.validateRequestAndSetRequestTenantId(any(), eq(body))).thenReturn(Set.of("pb"));
        when(applicationProperties.getAuthorizationUrl()).thenReturn("http://access-control/actions/test");
        when(restTemplate.postForEntity(any(), any(), eq(Void.class)))
                .thenThrow(new RestClientException("down"));

        assertThatThrownBy(() -> Mono.from(helper.apply(exchange, body)).block())
                .isInstanceOf(CustomException.class);
    }

    @Test
    void apply_centralInstance_setsTenantMdcWhenMissing() {
        ServerWebExchange exchange = exchangeFor("/secure");
        Map<String, Object> body = new HashMap<>();
        body.put(REQUEST_INFO_FIELD_NAME_PASCAL_CASE, Map.of());
        when(objectMapper.convertValue(body.get(REQUEST_INFO_FIELD_NAME_PASCAL_CASE), RequestInfo.class))
                .thenReturn(requestInfoWithUser("user-4", "pb"));
        when(centralInstanceUtil.getIsEnvironmentCentralInstance()).thenReturn(true);
        when(commonUtils.validateRequestAndSetRequestTenantId(any(), eq(body))).thenReturn(Set.of("pb.city"));
        when(commonUtils.getLowLevelTenantIdFromSet(any())).thenReturn("pb.city");
        when(applicationProperties.getAuthorizationUrl()).thenReturn("http://access-control/actions/test");
        when(restTemplate.postForEntity(eq("http://access-control/actions/test"), any(), eq(Void.class)))
                .thenReturn(ResponseEntity.ok().build());

        Mono.from(helper.apply(exchange, body)).block();

        assertThat(exchange.getAttributes()).containsEntry(TENANTID_MDC, "pb.city");
    }

    @Test
    void apply_mcpPath_usesGatewayRequestInfoAttribute() {
        ServerWebExchange exchange = exchangeFor("/upyog-mcp-server/mcp");
        Map<String, Object> body = Map.of("jsonrpc", "2.0");
        RequestInfo gatewayRequestInfo = requestInfoWithUser("mcp-user", "pb");
        exchange.getAttributes().put(UpyogMcpGatewaySupport.GATEWAY_REQUEST_INFO_ATTR, gatewayRequestInfo);
        when(centralInstanceUtil.getIsEnvironmentCentralInstance()).thenReturn(false);
        when(applicationProperties.getAuthorizationUrl()).thenReturn("http://access-control/actions/test");
        when(restTemplate.postForEntity(eq("http://access-control/actions/test"), any(), eq(Void.class)))
                .thenReturn(ResponseEntity.ok().build());

        Mono.from(helper.apply(exchange, body)).block();

        assertThat(exchange.getAttributes().get(CURRENT_REQUEST_SANITIZED_BODY)).isEqualTo(body);
    }

    @Test
    void apply_mcpPath_missingGatewayRequestInfo_throws() {
        ServerWebExchange exchange = exchangeFor("/upyog-mcp-server/mcp");
        Map<String, Object> body = Map.of();

        assertThatThrownBy(() -> Mono.from(helper.apply(exchange, body)).block())
                .isInstanceOf(CustomException.class)
                .hasMessageContaining("User information not found");
    }

    @Test
    void apply_mcpPath_resolvesTenantFromRequestWhenUserHasNoTenant() {
        ServerWebExchange exchange = exchangeFor("/upyog-mcp-server/mcp");
        Map<String, Object> body = Map.of("tenantId", "pb");
        Role role = Role.builder().code("CITIZEN").name("Citizen").build();
        User user = User.builder().uuid("u5").roles(List.of(role)).build();
        RequestInfo gatewayRequestInfo = RequestInfo.builder().userInfo(user).build();
        exchange.getAttributes().put(UpyogMcpGatewaySupport.GATEWAY_REQUEST_INFO_ATTR, gatewayRequestInfo);
        when(centralInstanceUtil.getIsEnvironmentCentralInstance()).thenReturn(false);
        when(commonUtils.getTenantIdsFromRequest(any(), eq(body))).thenReturn(Set.of("pb"));
        when(applicationProperties.getAuthorizationUrl()).thenReturn("http://access-control/actions/test");
        when(restTemplate.postForEntity(eq("http://access-control/actions/test"), any(), eq(Void.class)))
                .thenReturn(ResponseEntity.ok().build());

        Mono.from(helper.apply(exchange, body)).block();
    }

    @Test
    void apply_mcpPath_tenantMissing_throwsBadRequest() {
        ServerWebExchange exchange = exchangeFor("/upyog-mcp-server/mcp");
        Map<String, Object> body = Map.of();
        User user = User.builder().uuid("u6").roles(List.of()).build();
        exchange.getAttributes().put(UpyogMcpGatewaySupport.GATEWAY_REQUEST_INFO_ATTR,
                RequestInfo.builder().userInfo(user).build());
        when(commonUtils.getTenantIdsFromRequest(any(), eq(body))).thenReturn(Set.of());

        assertThatThrownBy(() -> Mono.from(helper.apply(exchange, body)).block())
                .isInstanceOf(CustomException.class)
                .hasMessageContaining("Could not resolve tenantId");
    }

    @Test
    void apply_userWithNullRoles_stillAuthorizesWhenAccessControlOk() {
        ServerWebExchange exchange = exchangeFor("/secure");
        Map<String, Object> body = new HashMap<>();
        body.put(REQUEST_INFO_FIELD_NAME_PASCAL_CASE, Map.of());
        User user = User.builder().uuid("user-null-roles").tenantId("pb").roles(List.of()).build();
        when(objectMapper.convertValue(body.get(REQUEST_INFO_FIELD_NAME_PASCAL_CASE), RequestInfo.class))
                .thenReturn(RequestInfo.builder().userInfo(user).build());
        when(centralInstanceUtil.getIsEnvironmentCentralInstance()).thenReturn(false);
        when(commonUtils.validateRequestAndSetRequestTenantId(any(), eq(body))).thenReturn(Set.of("pb"));
        when(applicationProperties.getAuthorizationUrl()).thenReturn("http://access-control/actions/test");
        when(restTemplate.postForEntity(eq("http://access-control/actions/test"), any(), eq(Void.class)))
                .thenReturn(ResponseEntity.ok().build());

        Mono.from(helper.apply(exchange, body)).block();
    }

    @Test
    void apply_centralInstance_sendsTenantHeaderOnAuthorizationCall() {
        ServerWebExchange exchange = exchangeFor("/secure");
        exchange.getAttributes().put(TENANTID_MDC, "pb.city");
        Map<String, Object> body = new HashMap<>();
        body.put(REQUEST_INFO_FIELD_NAME_PASCAL_CASE, Map.of());
        when(objectMapper.convertValue(body.get(REQUEST_INFO_FIELD_NAME_PASCAL_CASE), RequestInfo.class))
                .thenReturn(requestInfoWithUser("user-8", "pb"));
        when(centralInstanceUtil.getIsEnvironmentCentralInstance()).thenReturn(true);
        when(commonUtils.validateRequestAndSetRequestTenantId(any(), eq(body))).thenReturn(Set.of("pb"));
        when(applicationProperties.getAuthorizationUrl()).thenReturn("http://access-control/actions/test");
        ArgumentCaptor<org.springframework.http.HttpEntity<?>> captor =
                ArgumentCaptor.forClass(org.springframework.http.HttpEntity.class);
        when(restTemplate.postForEntity(eq("http://access-control/actions/test"), captor.capture(), eq(Void.class)))
                .thenReturn(ResponseEntity.ok().build());

        Mono.from(helper.apply(exchange, body)).block();

        assertThat(captor.getValue().getHeaders().getFirst("tenantId")).isEqualTo("pb.city");
    }

    @Test
    void apply_userRolesCarryTenantIds_collectsThemForAuthorization() {
        ServerWebExchange exchange = exchangeFor("/upyog-mcp-server/tools");
        Map<String, Object> body = Map.of();
        Role role = Role.builder().code("EMP").tenantId("pb.ward1").build();
        User user = User.builder().uuid("u9").roles(List.of(role)).build();
        exchange.getAttributes().put(UpyogMcpGatewaySupport.GATEWAY_REQUEST_INFO_ATTR,
                RequestInfo.builder().userInfo(user).build());
        when(centralInstanceUtil.getIsEnvironmentCentralInstance()).thenReturn(false);
        when(applicationProperties.getAuthorizationUrl()).thenReturn("http://access-control/actions/test");
        when(restTemplate.postForEntity(eq("http://access-control/actions/test"), any(), eq(Void.class)))
                .thenReturn(ResponseEntity.ok().build());

        Mono.from(helper.apply(exchange, body)).block();
    }

    @Test
    void apply_centralInstance_skipsTenantMdcWhenAlreadyPresent() {
        ServerWebExchange exchange = exchangeFor("/secure");
        exchange.getAttributes().put(TENANTID_MDC, "existing");
        Map<String, Object> body = new HashMap<>();
        body.put(REQUEST_INFO_FIELD_NAME_PASCAL_CASE, Map.of());
        when(objectMapper.convertValue(body.get(REQUEST_INFO_FIELD_NAME_PASCAL_CASE), RequestInfo.class))
                .thenReturn(requestInfoWithUser("user-7", "pb"));
        when(centralInstanceUtil.getIsEnvironmentCentralInstance()).thenReturn(true);
        when(commonUtils.validateRequestAndSetRequestTenantId(any(), eq(body))).thenReturn(Set.of("pb"));
        when(applicationProperties.getAuthorizationUrl()).thenReturn("http://access-control/actions/test");
        when(restTemplate.postForEntity(eq("http://access-control/actions/test"), any(), eq(Void.class)))
                .thenReturn(ResponseEntity.ok().build());

        Mono.from(helper.apply(exchange, body)).block();

        assertThat(exchange.getAttributes()).containsEntry(TENANTID_MDC, "existing");
    }

    @Test
    void apply_accessControlReturnsForbidden_throwsUnauthorizedCustomException() {
        ServerWebExchange exchange = exchangeFor("/secure");
        Map<String, Object> body = new HashMap<>();
        body.put(REQUEST_INFO_FIELD_NAME_PASCAL_CASE, Map.of());
        when(objectMapper.convertValue(body.get(REQUEST_INFO_FIELD_NAME_PASCAL_CASE), RequestInfo.class))
                .thenReturn(requestInfoWithUser("user-2", "pb"));
        when(centralInstanceUtil.getIsEnvironmentCentralInstance()).thenReturn(false);
        when(commonUtils.validateRequestAndSetRequestTenantId(any(), eq(body))).thenReturn(Set.of("pb"));
        when(applicationProperties.getAuthorizationUrl()).thenReturn("http://access-control/actions/test");
        when(restTemplate.postForEntity(any(), any(), eq(Void.class)))
                .thenThrow(new HttpClientErrorException(HttpStatus.FORBIDDEN));

        assertThatThrownBy(() -> Mono.from(helper.apply(exchange, body)).block())
                .isInstanceOfSatisfying(CustomException.class, ex ->
                        assertThat(ex.getMessage()).contains("not authorized"));
    }

    private static RequestInfo requestInfoWithUser(String uuid, String tenantId) {
        Role role = Role.builder().code("EMPLOYEE").name("Employee").tenantId(tenantId).build();
        User user = User.builder().uuid(uuid).tenantId(tenantId).roles(List.of(role)).build();
        return RequestInfo.builder().userInfo(user).build();
    }

    private static ServerWebExchange exchangeFor(String path) {
        ServerWebExchange exchange = org.mockito.Mockito.mock(ServerWebExchange.class);
        ServerHttpRequest request = org.mockito.Mockito.mock(ServerHttpRequest.class);
        RequestPath requestPath = org.mockito.Mockito.mock(RequestPath.class);
        lenient().when(requestPath.value()).thenReturn(path);
        lenient().when(request.getURI()).thenReturn(URI.create("http://localhost" + path));
        lenient().when(request.getMethod()).thenReturn(HttpMethod.POST);
        lenient().when(request.getPath()).thenReturn(requestPath);
        when(exchange.getRequest()).thenReturn(request);
        Map<String, Object> attributes = new HashMap<>();
        attributes.put(CORRELATION_ID_KEY, "test-correlation-id");
        lenient().when(exchange.getAttributes()).thenReturn(attributes);
        lenient().when(exchange.getAttribute(org.mockito.ArgumentMatchers.anyString()))
                .thenAnswer(invocation -> attributes.get(invocation.getArgument(0)));
        return exchange;
    }
}
