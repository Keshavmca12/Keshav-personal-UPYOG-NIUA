package org.egov.user.domain.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.time.Duration;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.security.oauth2.core.OAuth2RefreshToken;
import org.springframework.security.oauth2.server.authorization.OAuth2Authorization;
import org.springframework.security.oauth2.server.authorization.OAuth2TokenType;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class RedisOAuth2AuthorizationServiceTest {

    @Mock
    private RedisTemplate<String, Object> redisTemplate;
    @Mock
    private ValueOperations<String, Object> valueOps;

    private RedisOAuth2AuthorizationService service;

    @BeforeEach
    void setUp() {
        when(redisTemplate.opsForValue()).thenReturn(valueOps);
        service = new RedisOAuth2AuthorizationService(redisTemplate);
    }

    @Test
    void saveAndFindByToken() {
        OAuth2Authorization auth = mockAuthorization("id-1", "access-1", "refresh-1");
        when(valueOps.get("oauth2:authorization:id-1")).thenReturn(auth);
        when(valueOps.get("access_token:access-1")).thenReturn("id-1");

        service.save(auth);
        assertSame(auth, service.findById("id-1"));
        assertSame(auth, service.findByToken("access-1", OAuth2TokenType.ACCESS_TOKEN));
        verify(valueOps).set(eq("oauth2:authorization:id-1"), eq(auth), eq(Duration.ofMinutes(60)));
    }

    @Test
    void remove_deletesKeys() {
        OAuth2Authorization auth = mockAuthorization("id-2", "access-2", "refresh-2");
        service.remove(auth);
        verify(redisTemplate).delete("oauth2:authorization:id-2");
        verify(redisTemplate).delete("access_token:access-2");
        verify(redisTemplate).delete("access_token:refresh-2");
    }

    @Test
    void saveRemove_withoutAccessOrRefreshToken() {
        OAuth2Authorization auth = mock(OAuth2Authorization.class);
        when(auth.getId()).thenReturn("id-b");
        when(auth.getAccessToken()).thenReturn(null);
        when(auth.getRefreshToken()).thenReturn(null);
        service.save(auth);
        service.remove(auth);
        when(valueOps.get(anyString())).thenReturn(null);
        assertNull(service.findByToken("missing", OAuth2TokenType.ACCESS_TOKEN));
    }

    @Test
    void findByToken_handlesNonStringId() {
        when(valueOps.get("access_token:t")).thenReturn(42);
        when(valueOps.get("oauth2:authorization:42")).thenReturn(mock(OAuth2Authorization.class));
        assertNotNull(service.findByToken("t", OAuth2TokenType.ACCESS_TOKEN));
    }

    private static OAuth2Authorization mockAuthorization(String id, String accessToken, String refreshToken) {
        OAuth2Authorization auth = mock(OAuth2Authorization.class);
        when(auth.getId()).thenReturn(id);

        OAuth2Authorization.Token<OAuth2AccessToken> accessTokenHolder = mock(OAuth2Authorization.Token.class);
        OAuth2AccessToken access = new OAuth2AccessToken(
                OAuth2AccessToken.TokenType.BEARER, accessToken, null, null);
        when(accessTokenHolder.getToken()).thenReturn(access);
        when(auth.getAccessToken()).thenReturn(accessTokenHolder);

        if (refreshToken != null) {
            OAuth2Authorization.Token<OAuth2RefreshToken> refreshHolder = mock(OAuth2Authorization.Token.class);
            OAuth2RefreshToken refresh = new OAuth2RefreshToken(refreshToken, null, null);
            when(refreshHolder.getToken()).thenReturn(refresh);
            when(auth.getRefreshToken()).thenReturn(refreshHolder);
        } else {
            when(auth.getRefreshToken()).thenReturn(null);
        }
        return auth;
    }
}