package org.egov.user.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;
import org.springframework.security.config.annotation.web.configurers.CsrfConfigurer;
import org.springframework.security.config.annotation.web.configurers.oauth2.server.resource.OAuth2ResourceServerConfigurer;
import org.springframework.security.web.DefaultSecurityFilterChain;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Answers.RETURNS_DEEP_STUBS;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SecurityConfigCustomizerCoverageTest {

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
    void oauthChain_invokesCsrfAndAuthorizeCustomizers() throws Exception {
        HttpSecurity http = mock(HttpSecurity.class);
        when(http.securityMatcher(any(String.class))).thenReturn(http);
        when(http.csrf(any())).thenReturn(http);
        when(http.authorizeHttpRequests(any())).thenReturn(http);
        when(http.build()).thenReturn(mock(DefaultSecurityFilterChain.class));

        assertNotNull(config.oauthSecurityFilterChain(http));

        ArgumentCaptor<Customizer<CsrfConfigurer<HttpSecurity>>> csrfCaptor = ArgumentCaptor.forClass(Customizer.class);
        verify(http).csrf(csrfCaptor.capture());
        csrfCaptor.getValue().customize(mock(CsrfConfigurer.class, RETURNS_DEEP_STUBS));

        ArgumentCaptor<Customizer<AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry>> authCaptor =
                ArgumentCaptor.forClass(Customizer.class);
        verify(http).authorizeHttpRequests(authCaptor.capture());
        authCaptor.getValue().customize(
                mock(AuthorizeHttpRequestsConfigurer.AuthorizationManagerRequestMatcherRegistry.class, RETURNS_DEEP_STUBS));
    }

    @Test
    void appChain_invokesAuthorizeAndPermitMatchers() throws Exception {
        HttpSecurity http = mock(HttpSecurity.class);
        when(http.csrf(any())).thenReturn(http);
        when(http.authorizeHttpRequests(any())).thenReturn(http);
        when(http.build()).thenReturn(mock(DefaultSecurityFilterChain.class));

        assertNotNull(config.appSecurityFilterChain(http));

        ArgumentCaptor<Customizer<AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry>> authCaptor =
                ArgumentCaptor.forClass(Customizer.class);
        verify(http).authorizeHttpRequests(authCaptor.capture());
        authCaptor.getValue().customize(
                mock(AuthorizeHttpRequestsConfigurer.AuthorizationManagerRequestMatcherRegistry.class, RETURNS_DEEP_STUBS));
    }

    @Test
    void apiChain_invokesOAuth2ResourceServerCustomizer() throws Exception {
        HttpSecurity http = mock(HttpSecurity.class);
        when(http.securityMatcher(any(RequestMatcher.class))).thenReturn(http);
        when(http.csrf(any())).thenReturn(http);
        when(http.authorizeHttpRequests(any())).thenReturn(http);
        when(http.oauth2ResourceServer(any())).thenReturn(http);
        when(http.build()).thenReturn(mock(DefaultSecurityFilterChain.class));

        assertNotNull(config.apiSecurityFilterChain(http));

        ArgumentCaptor<Customizer<OAuth2ResourceServerConfigurer<HttpSecurity>>> oauthCaptor =
                ArgumentCaptor.forClass(Customizer.class);
        verify(http).oauth2ResourceServer(oauthCaptor.capture());
        OAuth2ResourceServerConfigurer<HttpSecurity> oauthCfg =
                mock(OAuth2ResourceServerConfigurer.class, RETURNS_DEEP_STUBS);
        oauthCaptor.getValue().customize(oauthCfg);
        verify(oauthCfg).opaqueToken(any());
    }
}