package com.example.gateway.filters.pre.helpers;

import static com.example.gateway.constants.GatewayConstants.AUTH_BOOLEAN_FLAG_NAME;
import static com.example.gateway.constants.GatewayConstants.OPEN_ENDPOINT_MESSAGE;
import static com.example.gateway.constants.GatewayConstants.REQUEST_INFO_FIELD_NAME_PASCAL_CASE;

import java.util.List;
import java.util.Map;

import org.egov.common.contract.request.RequestInfo;
import org.egov.tracer.model.CustomException;
import org.reactivestreams.Publisher;
import org.springframework.cloud.gateway.filter.factory.rewrite.RewriteFunction;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.util.ObjectUtils;
import org.springframework.web.server.ServerWebExchange;

import com.example.gateway.config.ApplicationProperties;
import com.fasterxml.jackson.databind.ObjectMapper;

import lombok.extern.slf4j.Slf4j;
import reactor.core.publisher.Mono;

@Slf4j
@Component
public class AuthPreCheckFilterHelper implements RewriteFunction<Map<String, Object>, Map<String, Object>> {

	private final List<String> openEndpointsWhitelist;
    private final List<String> mixedModeEndpointsWhitelist;
    private final ObjectMapper objectMapper;

    public static final String AUTH_TOKEN_RETRIEVE_FAILURE_MESSAGE = "Retrieving of auth token failed";
    public static final String ROUTING_TO_ANONYMOUS_ENDPOINT_MESSAGE = "Routing to anonymous endpoint: {}";
    public static final String ROUTING_TO_PROTECTED_ENDPOINT_RESTRICTED_MESSAGE =
            "Routing to protected endpoint {} restricted - No auth token";
    public static final String UNAUTHORIZED_USER_MESSAGE = "You are not authorized to access this resource";
    public static final String PROCEED_ROUTING_MESSAGE = "Routing to an endpoint: {} - auth provided";

    public AuthPreCheckFilterHelper(ApplicationProperties applicationProperties,
    		ObjectMapper objectMapper) {
        this.openEndpointsWhitelist = applicationProperties.getOpenEndpointsWhitelist();
        this.mixedModeEndpointsWhitelist = applicationProperties.getMixedModeEndpointsWhitelist();
        this.objectMapper = objectMapper;
    }


    @Override
    public Publisher<Map<String, Object>> apply(ServerWebExchange exchange, Map<String, Object> body) {

        String authToken = null;
        String endPointPath = exchange.getRequest().getPath().value();

        if (openEndpointsWhitelist.contains(endPointPath)) {
            exchange.getAttributes().put(AUTH_BOOLEAN_FLAG_NAME, Boolean.FALSE);
            log.info(OPEN_ENDPOINT_MESSAGE, endPointPath);
            return Mono.just(body);
        }

        try {
        	if(body!=null) {
            RequestInfo requestInfo = objectMapper.convertValue(body.get(REQUEST_INFO_FIELD_NAME_PASCAL_CASE), RequestInfo.class);
            authToken = requestInfo.getAuthToken();}
        	else {
            HttpHeaders httpHeader=exchange.getRequest().getHeaders();
            authToken=httpHeader.get("Auth-Token").get(0);

        	}

        } catch (Exception e) {
            log.error(AUTH_TOKEN_RETRIEVE_FAILURE_MESSAGE, e);
            authToken = null;
        }

        if (ObjectUtils.isEmpty(authToken)) {
        	log.info("Mixed endpoints: {}", mixedModeEndpointsWhitelist);
        	log.info("endPointPath: {}", endPointPath);
            if (mixedModeEndpointsWhitelist.contains(endPointPath)) {
                log.info(ROUTING_TO_ANONYMOUS_ENDPOINT_MESSAGE, endPointPath);
                exchange.getAttributes().put(AUTH_BOOLEAN_FLAG_NAME, Boolean.FALSE);
            } else {
                log.info(ROUTING_TO_PROTECTED_ENDPOINT_RESTRICTED_MESSAGE, endPointPath);
                CustomException customException = new CustomException(UNAUTHORIZED_USER_MESSAGE, UNAUTHORIZED_USER_MESSAGE);
                customException.setCode(HttpStatus.UNAUTHORIZED.toString());
                throw customException;
            }
        } else {
            log.info(PROCEED_ROUTING_MESSAGE, endPointPath);
            exchange.getAttributes().put(AUTH_BOOLEAN_FLAG_NAME, Boolean.TRUE);

        }
        if(body==null) {
        	return Mono.empty();
        }
        return Mono.just(body);
    }
}