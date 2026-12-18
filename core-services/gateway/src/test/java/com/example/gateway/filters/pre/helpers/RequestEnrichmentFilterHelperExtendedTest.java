package com.example.gateway.filters.pre.helpers;

import com.example.gateway.utils.CommonUtils;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import org.egov.common.contract.request.RequestInfo;
import org.egov.common.contract.request.User;
import org.egov.common.utils.MultiStateInstanceUtil;
import org.egov.tracer.model.CustomException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.server.RequestPath;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.HashMap;
import java.util.Map;

import static com.example.gateway.constants.GatewayConstants.CORRELATION_ID_KEY;
import static com.example.gateway.constants.GatewayConstants.REQUEST_INFO_FIELD_NAME_CAMEL_CASE;
import static com.example.gateway.constants.GatewayConstants.REQUEST_INFO_FIELD_NAME_PASCAL_CASE;
import static com.example.gateway.constants.GatewayConstants.TENANTID_MDC;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class RequestEnrichmentFilterHelperExtendedTest {

    @Mock
    private MultiStateInstanceUtil centralInstanceUtil;
    @Mock
    private CommonUtils commonUtils;
    @Test
    void apply_compatibleJsonBody_enrichesCorrelationIdOnRequestInfo() {
        RequestEnrichmentFilterHelper helper =
                new RequestEnrichmentFilterHelper(centralInstanceUtil, commonUtils, new ObjectMapper());
        ServerWebExchange exchange = exchange(HttpMethod.POST, MediaType.APPLICATION_JSON);
        Map<String, Object> body = new HashMap<>();
        RequestInfo requestInfo = RequestInfo.builder().apiId("rainmaker").build();
        body.put(REQUEST_INFO_FIELD_NAME_PASCAL_CASE, new ObjectMapper().convertValue(requestInfo, Map.class));

        Mono.from(helper.apply(exchange, body)).block();

        Object enriched = body.get(REQUEST_INFO_FIELD_NAME_PASCAL_CASE);
        assertThat(enriched).isInstanceOf(RequestInfo.class);
        assertThat(((RequestInfo) enriched).getCorrelationId()).isEqualTo("corr-enrich");
    }

    @Test
    void apply_camelCaseRequestInfoField_enrichesBody() {
        RequestEnrichmentFilterHelper helper =
                new RequestEnrichmentFilterHelper(centralInstanceUtil, commonUtils, new ObjectMapper());
        ServerWebExchange exchange = exchange(HttpMethod.POST, MediaType.APPLICATION_JSON);
        Map<String, Object> body = new HashMap<>();
        RequestInfo requestInfo = RequestInfo.builder().apiId("rainmaker").build();
        body.put(REQUEST_INFO_FIELD_NAME_CAMEL_CASE, new ObjectMapper().convertValue(requestInfo, Map.class));

        Mono.from(helper.apply(exchange, body)).block();

        assertThat(body.get(REQUEST_INFO_FIELD_NAME_CAMEL_CASE)).isInstanceOf(RequestInfo.class);
    }

    @Test
    void apply_nullBody_returnsEmptyPublisher() {
        RequestEnrichmentFilterHelper helper =
                new RequestEnrichmentFilterHelper(centralInstanceUtil, commonUtils, new ObjectMapper());
        ServerWebExchange exchange = exchange(HttpMethod.GET, null);

        assertThat(Mono.from(helper.apply(exchange, null)).block()).isNull();
    }

    @Test
    void apply_bodyWithoutRequestInfo_skipsEnrichment() {
        RequestEnrichmentFilterHelper helper =
                new RequestEnrichmentFilterHelper(centralInstanceUtil, commonUtils, new ObjectMapper());
        ServerWebExchange exchange = exchange(HttpMethod.POST, MediaType.APPLICATION_JSON);
        Map<String, Object> body = new HashMap<>();
        body.put("other", "data");

        Mono.from(helper.apply(exchange, body)).block();

        assertThat(body).doesNotContainKey(REQUEST_INFO_FIELD_NAME_PASCAL_CASE);
    }

    @Test
    void apply_multipartWithUser_addsUserInfoHeader() {
        RequestEnrichmentFilterHelper helper =
                new RequestEnrichmentFilterHelper(centralInstanceUtil, commonUtils, new ObjectMapper());
        ServerWebExchange exchange = exchange(HttpMethod.POST, MediaType.MULTIPART_FORM_DATA);
        Map<String, Object> body = new HashMap<>();
        User user = User.builder().uuid("u1").name("Citizen").build();
        RequestInfo requestInfo = RequestInfo.builder().userInfo(user).build();
        body.put(REQUEST_INFO_FIELD_NAME_PASCAL_CASE, new ObjectMapper().convertValue(requestInfo, Map.class));

        Mono.from(helper.apply(exchange, body)).block();

        verify(exchange.getRequest().mutate(), atLeastOnce()).headers(any());
    }

    @Test
    void apply_centralInstance_addsRequestTenantIdHeader() {
        when(centralInstanceUtil.getIsEnvironmentCentralInstance()).thenReturn(true);
        RequestEnrichmentFilterHelper helper =
                new RequestEnrichmentFilterHelper(centralInstanceUtil, commonUtils, new ObjectMapper());
        ServerWebExchange exchange = exchange(HttpMethod.POST, MediaType.APPLICATION_JSON);
        exchange.getAttributes().put(TENANTID_MDC, "pb.city");
        Map<String, Object> body = new HashMap<>();
        RequestInfo requestInfo = RequestInfo.builder().apiId("rainmaker").build();
        body.put(REQUEST_INFO_FIELD_NAME_PASCAL_CASE, new ObjectMapper().convertValue(requestInfo, Map.class));

        Mono.from(helper.apply(exchange, body)).block();

        verify(exchange.getRequest().mutate(), atLeastOnce()).headers(any());
    }

    private static ServerWebExchange exchange(HttpMethod method, MediaType contentType) {
        ServerWebExchange exchange = mock(ServerWebExchange.class);
        ServerHttpRequest request = mock(ServerHttpRequest.class);
        ServerHttpRequest.Builder builder = mock(ServerHttpRequest.Builder.class);
        RequestPath requestPath = mock(RequestPath.class);
        HttpHeaders headers = new HttpHeaders();
        if (contentType != null) {
            headers.setContentType(contentType);
        }
        lenient().when(requestPath.value()).thenReturn("/service/_create");
        lenient().when(request.getPath()).thenReturn(requestPath);
        lenient().when(request.getHeaders()).thenReturn(headers);
        lenient().when(request.getMethod()).thenReturn(method);
        lenient().when(request.mutate()).thenReturn(builder);
        lenient().when(builder.headers(any())).thenReturn(builder);
        lenient().when(builder.build()).thenReturn(request);
        when(exchange.getRequest()).thenReturn(request);
        Map<String, Object> attributes = new HashMap<>();
        attributes.put(CORRELATION_ID_KEY, "corr-enrich");
        when(exchange.getAttributes()).thenReturn(attributes);
        return exchange;
    }
}