package org.egov.user.security;

import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.web.DefaultSecurityFilterChain;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Answers.RETURNS_DEEP_STUBS;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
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

        ArgumentCaptor<RequestMatcher> matcherCaptor = ArgumentCaptor.forClass(RequestMatcher.class);
        verify(http).securityMatcher(matcherCaptor.capture());
        RequestMatcher matcher = matcherCaptor.getValue();

        HttpServletRequest api = mock(HttpServletRequest.class);
        when(api.getRequestURI()).thenReturn("/api/users");
        assertTrue(matcher.matches(api));

        HttpServletRequest secure = mock(HttpServletRequest.class);
        when(secure.getRequestURI()).thenReturn("/secure/profile");
        assertTrue(matcher.matches(secure));

        HttpServletRequest other = mock(HttpServletRequest.class);
        when(other.getRequestURI()).thenReturn("/public");
        assertFalse(matcher.matches(other));
    }
}