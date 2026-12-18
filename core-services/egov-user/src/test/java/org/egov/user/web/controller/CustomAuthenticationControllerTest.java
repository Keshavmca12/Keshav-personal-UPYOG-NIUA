package org.egov.user.web.controller;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CustomAuthenticationControllerTest {

    @Test
    void oauth_constants_are_defined() {
        assertThat(OAuthTokenConstants.GRANT_TYPE_PASSWORD).isEqualTo("password");
        assertThat(OAuthTokenConstants.DEFAULT_SCOPE).isEqualTo("read write");
    }
}