package org.egov.user.security;

import com.nimbusds.jose.jwk.source.JWKSource;
import com.nimbusds.jose.proc.SecurityContext;
import org.egov.user.domain.service.RedisOAuth2AuthorizationService;
import org.egov.user.security.oauth2.custom.CustomTokenEnhancer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.server.authorization.OAuth2AuthorizationService;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClientRepository;
import org.springframework.security.oauth2.server.authorization.settings.AuthorizationServerSettings;
import org.springframework.security.oauth2.server.authorization.token.OAuth2TokenGenerator;
import org.springframework.security.web.DefaultSecurityFilterChain;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Answers.RETURNS_DEEP_STUBS;
import org.mockito.MockedStatic;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;
import org.springframework.security.config.annotation.web.configurers.ExceptionHandlingConfigurer;
import org.springframework.security.oauth2.server.authorization.config.annotation.web.configurers.OAuth2AuthorizationServerConfigurer;
import org.springframework.security.oauth2.server.authorization.config.annotation.web.configuration.OAuth2AuthorizationServerConfiguration;

import java.security.KeyPairGenerator;
import java.security.NoSuchAlgorithmException;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.mockito.ArgumentCaptor;

class AuthorizationServerConfigurationTest {

    private AuthorizationServerConfiguration configuration;

    @BeforeEach
    void setUp() {
        configuration = new AuthorizationServerConfiguration();
        ReflectionTestUtils.setField(configuration, "host", "localhost");
        ReflectionTestUtils.setField(configuration, "userHost", "http://localhost:8081");
        ReflectionTestUtils.setField(configuration, "accessTokenValidityInMinutes", 20);
        ReflectionTestUtils.setField(configuration, "refreshTokenValidityInMinutes", 30);
        ReflectionTestUtils.setField(configuration, "oauthClientSecret", "secret");
        ReflectionTestUtils.setField(configuration, "passwordEncoder", new BCryptPasswordEncoder());
        ReflectionTestUtils.setField(configuration, "customTokenEnhancer", new CustomTokenEnhancer());
        ReflectionTestUtils.setField(configuration, "redisTemplate", mock(RedisTemplate.class));
    }

    @Test
    void authServerLoginSecurityFilterChain() throws Exception {
        HttpSecurity http = mock(HttpSecurity.class);
        when(http.authorizeHttpRequests(any())).thenReturn(http);
        when(http.formLogin(any())).thenReturn(http);
        when(http.build()).thenReturn(mock(DefaultSecurityFilterChain.class));
        assertNotNull(configuration.authServerSecurityFilterChain(http));
        ArgumentCaptor<Customizer<AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry>> authCaptor =
                ArgumentCaptor.forClass(Customizer.class);
        verify(http).authorizeHttpRequests(authCaptor.capture());
        authCaptor.getValue().customize(
                mock(AuthorizeHttpRequestsConfigurer.AuthorizationManagerRequestMatcherRegistry.class, RETURNS_DEEP_STUBS));
        ArgumentCaptor<Customizer<org.springframework.security.config.annotation.web.configurers.FormLoginConfigurer<HttpSecurity>>> formCaptor =
                ArgumentCaptor.forClass(Customizer.class);
        verify(http).formLogin(formCaptor.capture());
        formCaptor.getValue().customize(
                mock(org.springframework.security.config.annotation.web.configurers.FormLoginConfigurer.class, RETURNS_DEEP_STUBS));
    }

    @Test
    void authorizationServerSecurityFilterChain_invokesOidcAndExceptionHandling() throws Exception {
        HttpSecurity http = mock(HttpSecurity.class);
        when(http.securityMatcher(any(org.springframework.security.web.util.matcher.RequestMatcher.class))).thenReturn(http);
        OAuth2AuthorizationServerConfigurer serverConfigurer =
                mock(OAuth2AuthorizationServerConfigurer.class, RETURNS_DEEP_STUBS);
        when(http.getConfigurer(OAuth2AuthorizationServerConfigurer.class)).thenReturn(serverConfigurer);
        when(http.exceptionHandling(any())).thenReturn(http);
        when(http.build()).thenReturn(mock(DefaultSecurityFilterChain.class));

        try (MockedStatic<OAuth2AuthorizationServerConfiguration> staticMock =
                     mockStatic(OAuth2AuthorizationServerConfiguration.class)) {
            staticMock.when(() -> OAuth2AuthorizationServerConfiguration.applyDefaultSecurity(http))
                    .thenAnswer(inv -> null);
            assertNotNull(configuration.authorizationServerSecurityFilterChain(http));
        }
        verify(serverConfigurer).oidc(any());
        ArgumentCaptor<Customizer<ExceptionHandlingConfigurer<HttpSecurity>>> exCaptor =
                ArgumentCaptor.forClass(Customizer.class);
        verify(http).exceptionHandling(exCaptor.capture());
        exCaptor.getValue().customize(mock(ExceptionHandlingConfigurer.class, RETURNS_DEEP_STUBS));
    }

    @Test
    void generateRsaKey_wrapsAlgorithmFailure() {
        try (MockedStatic<KeyPairGenerator> kpg = mockStatic(KeyPairGenerator.class)) {
            kpg.when(() -> KeyPairGenerator.getInstance("RSA")).thenThrow(new NoSuchAlgorithmException("no"));
            assertThrows(IllegalStateException.class,
                    () -> ReflectionTestUtils.invokeMethod(configuration, "generateRsaKey"));
        }
    }

    @Test
    void authorizationService_andClientRepository() {
        RedisTemplate<String, Object> redis = mock(RedisTemplate.class);
        OAuth2AuthorizationService service = configuration.authorizationService(redis);
        RegisteredClientRepository clients = configuration.registeredClientRepository();
        assertInstanceOf(RedisOAuth2AuthorizationService.class, service);
        assertNotNull(clients.findByClientId("egov-user-client"));
    }

    @Test
    void jwkAndJwtBeans() {
        JWKSource<SecurityContext> jwkSource = configuration.jwkSource();
        JwtDecoder decoder = configuration.jwtDecoder(jwkSource);
        JwtEncoder encoder = configuration.jwtEncoder(jwkSource);
        assertNotNull(jwkSource);
        assertNotNull(decoder);
        assertNotNull(encoder);
    }

    @Test
    void tokenGenerator_jwtFormat() {
        ReflectionTestUtils.setField(configuration, "tokenFormat", "jwt");
        JwtEncoder encoder = configuration.jwtEncoder(configuration.jwkSource());
        OAuth2TokenGenerator<?> generator = configuration.tokenGenerator(encoder);
        assertNotNull(generator);
    }

    @Test
    void tokenGenerator_opaqueFormat() {
        ReflectionTestUtils.setField(configuration, "tokenFormat", "opaque");
        JwtEncoder encoder = configuration.jwtEncoder(configuration.jwkSource());
        OAuth2TokenGenerator<?> generator = configuration.tokenGenerator(encoder);
        assertNotNull(generator);
    }

    @Test
    void authorizationServerSettingsBean() {
        AuthorizationServerSettings settings = configuration.authorizationServerSettings();
        assertNotNull(settings);
    }
}