package org.egov.user.security.oauth2.custom;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.OAuth2RefreshToken;
import org.springframework.security.oauth2.server.authorization.OAuth2TokenType;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClient;
import org.springframework.security.oauth2.server.authorization.token.OAuth2TokenContext;

import java.util.Map;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CustomOpaqueRefreshTokenGeneratorTest {

    @Mock private RedisTemplate<String, Object> redisTemplate;
    @Mock private ValueOperations<String, Object> valueOps;
    @Mock private OAuth2TokenContext context;
    @Mock private Authentication principal;
    @Mock private RegisteredClient registeredClient;

    private final CustomOpaqueRefreshTokenGenerator generator = new CustomOpaqueRefreshTokenGenerator();

    @BeforeEach
    void setUp() {
        generator.setRedisTemplate(redisTemplate);
        when(redisTemplate.opsForValue()).thenReturn(valueOps);
    }

    @Test
    void generate_nonRefreshTokenType_returnsNull() {
        OAuth2TokenType type = new OAuth2TokenType("access_token");
        when(context.getTokenType()).thenReturn(type);
        assertNull(generator.generate(context));
    }

    @Test
    void generate_refreshToken_storesMetadata() {
        when(context.getTokenType()).thenReturn(OAuth2TokenType.REFRESH_TOKEN);
        when(context.getPrincipal()).thenReturn(principal);
        when(principal.getName()).thenReturn("user");
        when(context.getRegisteredClient()).thenReturn(registeredClient);
        when(registeredClient.getClientId()).thenReturn("client");

        OAuth2RefreshToken token = generator.generate(context);
        assertNotNull(token);
        assertNotNull(token.getTokenValue());
        verify(valueOps).set(startsWith("refresh_token:"), any(Map.class), eq(1209600L), eq(TimeUnit.MINUTES));
    }

    @Test
    void generate_refreshToken_withoutPrincipal() {
        when(context.getTokenType()).thenReturn(OAuth2TokenType.REFRESH_TOKEN);
        when(context.getPrincipal()).thenReturn(null);
        assertNotNull(generator.generate(context));
    }

    @Test
    void getRefreshTokenMetadata_and_revoke() {
        when(valueOps.get("refresh_token:abc")).thenReturn(Map.of("tokenType", "refresh_token"));
        assertEquals("refresh_token", generator.getRefreshTokenMetadata("abc").get("tokenType"));
        generator.revokeRefreshToken("abc");
        verify(redisTemplate).delete("refresh_token:abc");
    }
}