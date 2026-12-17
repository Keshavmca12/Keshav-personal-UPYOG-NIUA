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
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;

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
        HttpSecurity http = mock(HttpSecurity.class, RETURNS_DEEP_STUBS);
        when(http.build()).thenReturn(mock(DefaultSecurityFilterChain.class));
        assertNotNull(configuration.authServerSecurityFilterChain(http));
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