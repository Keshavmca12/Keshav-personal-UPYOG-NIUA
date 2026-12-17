package org.egov.user.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.web.DefaultSecurityFilterChain;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Answers.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;

class SecurityConfigTest {

    private SecurityConfig config;

    @BeforeEach
    void setUp() {
        config = new SecurityConfig();
        ReflectionTestUtils.setField(config, "oauthClientId", "egov-user-client");
        ReflectionTestUtils.setField(config, "oauthClientSecret", "secret");
        ReflectionTestUtils.setField(config, "customAuthProvider", mock(AuthenticationProvider.class));
        ReflectionTestUtils.setField(config, "preAuthProvider", mock(AuthenticationProvider.class));
    }

    @Test
    void oauthSecurityFilterChain() throws Exception {
        HttpSecurity http = mock(HttpSecurity.class, RETURNS_DEEP_STUBS);
        DefaultSecurityFilterChain chain = mock(DefaultSecurityFilterChain.class);
        when(http.build()).thenReturn(chain);
        assertNotNull(config.oauthSecurityFilterChain(http));
    }

    @Test
    void appSecurityFilterChain() throws Exception {
        HttpSecurity http = mock(HttpSecurity.class, RETURNS_DEEP_STUBS);
        when(http.build()).thenReturn(mock(DefaultSecurityFilterChain.class));
        assertNotNull(config.appSecurityFilterChain(http));
    }

    @Test
    void apiSecurityFilterChain() throws Exception {
        HttpSecurity http = mock(HttpSecurity.class, RETURNS_DEEP_STUBS);
        when(http.build()).thenReturn(mock(DefaultSecurityFilterChain.class));
        assertNotNull(config.apiSecurityFilterChain(http));
    }
}