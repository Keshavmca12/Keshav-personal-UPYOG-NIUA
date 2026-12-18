package org.egov.user.web.controller;

/** Shared OAuth token endpoint literals for {@link CustomAuthenticationController}. */
final class OAuthTokenConstants {

    static final String GRANT_TYPE_PASSWORD = "password";
    static final String GRANT_TYPE_CLIENT_CREDENTIALS = "client_credentials";
    static final String UNSUPPORTED_GRANT_TYPE = "unsupported_grant_type";
    static final String INVALID_GRANT = "invalid_grant";
    static final String INVALID_REQUEST = "invalid_request";
    static final String SERVER_ERROR = "server_error";
    static final String PARAM_TENANT_ID = "tenantId";
    static final String PARAM_USER_TYPE = "userType";
    static final String PARAM_SCOPE = "scope";
    static final String PARAM_IS_INTERNAL = "isInternal";
    static final String RESPONSE_INFO = "ResponseInfo";
    static final String ACCESS_TOKEN = "access_token";
    static final String TOKEN_TYPE = "token_type";
    static final String TOKEN_TYPE_BEARER = "Bearer";
    static final String DEFAULT_SCOPE = "read write";
    static final String GRANT_TYPE = "grant_type";
    static final String FORMAT_OPAQUE = "opaque";
    static final String USER_NAME = "userName";
    static final String ACTIVE = "active";
    static final String USER_REQUEST = "UserRequest";
    static final String USER_ID = "userId";
    static final String ACCESS_TOKEN_GENERATED_MSG = "Access Token generated successfully";
    static final String ACCESS_TOKEN_KEY_PREFIX = "access_token:";
    static final String ISSUER = "http://localhost:8080";
    static final String CLIENT_ID = "egov-user-client";
    static final String REFRESH_TOKEN = "refresh_token";
    static final String REFRESH_TOKEN_KEY_PREFIX = "refresh_token:";
    static final String ERROR = "error";
    static final String CLIENT_ACCESS_TOKEN_MSG = "Client Access Token generated successfully";

    private OAuthTokenConstants() {
    }
}