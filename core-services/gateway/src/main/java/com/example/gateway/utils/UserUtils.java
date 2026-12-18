package com.example.gateway.utils;

import com.example.gateway.config.ApplicationProperties;
import lombok.extern.slf4j.Slf4j;
import org.egov.common.contract.request.User;
import org.egov.common.contract.user.UserDetailResponse;
import org.egov.common.contract.user.UserSearchRequest;
import org.egov.common.utils.MultiStateInstanceUtil;
import org.egov.tracer.model.CustomException;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;
import org.springframework.web.client.RestTemplate;

import java.util.Collections;

import static com.example.gateway.constants.GatewayConstants.CORRELATION_ID_HEADER_NAME;
import static com.example.gateway.constants.GatewayConstants.REQUEST_TENANT_ID_KEY;

@Slf4j
@Component
public class UserUtils {

    private final RestTemplate restTemplate;
    private final ApplicationProperties applicationProperties;
    private final MultiStateInstanceUtil multiStateInstanceUtil;

    public UserUtils(RestTemplate restTemplate, ApplicationProperties applicationProperties,
                     MultiStateInstanceUtil multiStateInstanceUtil) {
        this.restTemplate = restTemplate;
        this.applicationProperties = applicationProperties;
        this.multiStateInstanceUtil = multiStateInstanceUtil;
    }

    public User getUser(String authToken) {
        String authURL = String.format("%s%s%s", applicationProperties.getAuthServiceHost(), applicationProperties.getAuthUri(), authToken);

        try {
            return restTemplate.postForObject(authURL, null, User.class);
        } catch (Exception e) {
            throw new CustomException("Exception occurred while fetching user: ", e.getMessage());
        }
    }

    @Cacheable(value = "systemUser" , sync = true)
    public User fetchSystemUser(String tenantId, String correlationId) {

        UserSearchRequest userSearchRequest =new UserSearchRequest();
        userSearchRequest.setRoleCodes(Collections.singletonList("ANONYMOUS"));
        userSearchRequest.setUserType("SYSTEM");
        userSearchRequest.setPageSize(1);
        userSearchRequest.setTenantId(tenantId);

        final HttpHeaders headers = new HttpHeaders();
        headers.add(CORRELATION_ID_HEADER_NAME, correlationId);
        if (Boolean.TRUE.equals(multiStateInstanceUtil.getIsEnvironmentCentralInstance())) {
            headers.add(REQUEST_TENANT_ID_KEY, tenantId);
        }
        final HttpEntity<Object> httpEntity = new HttpEntity<>(userSearchRequest, headers);

        String uri = applicationProperties.getUserSearchURI();
        User user = null;
        try {
            UserDetailResponse response = restTemplate.postForObject(uri, httpEntity, UserDetailResponse.class);
            if (!CollectionUtils.isEmpty(response.getUser())) {
                user = response.getUser().get(0);
            }
        } catch(Exception e) {
            log.error("Exception while fetching system user: ",e);
        }

        return user;
    }

}