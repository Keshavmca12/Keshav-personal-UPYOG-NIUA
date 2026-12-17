package org.egov.user.domain.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.time.Duration;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.SetOperations;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.security.oauth2.core.OAuth2RefreshToken;
import org.springframework.security.oauth2.server.authorization.OAuth2Authorization;
import org.springframework.security.oauth2.server.authorization.OAuth2TokenType;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class EnhancedRedisOAuth2AuthorizationServiceTest {

    @Mock
    private RedisTemplate<String, Object> redisTemplate;
    @Mock
    private ValueOperations<String, Object> valueOps;
    @Mock
    private SetOperations<String, Object> setOps;

    private EnhancedRedisOAuth2AuthorizationService service;

    @BeforeEach
    void setUp() {
        when(redisTemplate.opsForValue()).thenReturn(valueOps);
        when(redisTemplate.opsForSet()).thenReturn(setOps);
        service = new EnhancedRedisOAuth2AuthorizationService(redisTemplate);
    }

    @Test
    void saveAndFindById_roundTrip() {
        OAuth2Authorization auth = mockAuthorization("id-1", "user1", "access-1", "refresh-1");
        when(valueOps.get("oauth2:authorization:id-1")).thenReturn(auth);
        when(valueOps.get("access_token:access-1")).thenReturn("id-1");

        service.save(auth);
        assertSame(auth, service.findById("id-1"));
        assertSame(auth, service.findByToken("access-1", OAuth2TokenType.ACCESS_TOKEN));

        verify(valueOps).set(eq("oauth2:authorization:id-1"), eq(auth), eq(Duration.ofMinutes(60)));
        verify(setOps).add(eq("access_token:user:tokens:user1"), eq("id-1"));
    }

    @Test
    void remove_deletesIndexes() {
        OAuth2Authorization auth = mockAuthorization("id-2", "user2", "access-2", "refresh-2");
        service.remove(auth);
        verify(redisTemplate).delete("oauth2:authorization:id-2");
        verify(redisTemplate).delete("access_token:access-2");
        verify(redisTemplate).delete("access_token:refresh-2");
        verify(setOps).remove("access_token:user:tokens:user2", "id-2");
    }

    @Test
    void findByPrincipalName_returnsAuthorizations() {
        when(setOps.members("access_token:user:tokens:user3")).thenReturn(Set.of("id-3"));
        OAuth2Authorization auth = mockAuthorization("id-3", "user3", "access-3", null);
        when(valueOps.get("oauth2:authorization:id-3")).thenReturn(auth);

        assertEquals(1, service.findByPrincipalName("user3").size());
    }

    @Test
    void saveRemove_withoutTokensAndFindMisses() {
        OAuth2Authorization bare = mock(OAuth2Authorization.class);
        when(bare.getId()).thenReturn("id-bare");
        when(bare.getPrincipalName()).thenReturn("user-b");
        when(bare.getAccessToken()).thenReturn(null);
        when(bare.getRefreshToken()).thenReturn(null);
        service.save(bare);
        service.remove(bare);
        when(valueOps.get(anyString())).thenReturn(null);
        assertNull(service.findByToken("nope", OAuth2TokenType.ACCESS_TOKEN));
        when(setOps.members(anyString())).thenReturn(null);
        assertTrue(service.findByPrincipalName("user-b").isEmpty());
        when(setOps.members("access_token:user:tokens:user-miss")).thenReturn(Set.of("missing-id"));
        when(valueOps.get("oauth2:authorization:missing-id")).thenReturn(null);
        assertTrue(service.findByPrincipalName("user-miss").isEmpty());
    }

    @Test
    void removeTokensByPrincipalName_invokesRemove() {
        when(setOps.members("access_token:user:tokens:user4")).thenReturn(Set.of("id-4"));
        OAuth2Authorization auth = mockAuthorization("id-4", "user4", "access-4", null);
        when(valueOps.get("oauth2:authorization:id-4")).thenReturn(auth);

        service.removeTokensByPrincipalName("user4");
        verify(redisTemplate).delete("oauth2:authorization:id-4");
    }

    private static OAuth2Authorization mockAuthorization(
            String id, String principal, String accessToken, String refreshToken) {
        OAuth2Authorization auth = mock(OAuth2Authorization.class);
        when(auth.getId()).thenReturn(id);
        when(auth.getPrincipalName()).thenReturn(principal);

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