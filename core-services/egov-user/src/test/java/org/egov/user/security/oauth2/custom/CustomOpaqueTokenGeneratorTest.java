package org.egov.user.security.oauth2.custom;

import org.egov.user.domain.model.SecureUser;
import org.egov.user.domain.model.enums.UserType;
import org.egov.user.domain.service.UserService;
import org.egov.user.web.contract.auth.Role;
import org.egov.user.web.contract.auth.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.security.oauth2.server.authorization.OAuth2TokenType;
import org.springframework.security.oauth2.server.authorization.token.OAuth2TokenContext;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CustomOpaqueTokenGeneratorTest {

    @Mock private RedisTemplate<String, Object> redisTemplate;
    @Mock private ValueOperations<String, Object> valueOps;
    @Mock private UserService userService;
    @Mock private OAuth2TokenContext context;

    private final CustomOpaqueTokenGenerator generator = new CustomOpaqueTokenGenerator();

    @BeforeEach
    void setUp() {
        generator.setRedisTemplate(redisTemplate);
        generator.setUserService(userService);
        when(redisTemplate.opsForValue()).thenReturn(valueOps);
    }

    @Test
    void generate_wrongTokenType_returnsNull() {
        when(context.getTokenType()).thenReturn(new OAuth2TokenType("refresh_token"));
        assertNull(generator.generate(context));
    }

    @Test
    void generate_accessToken_withSecureUser_decryptsAndStoresRoles() {
        when(context.getTokenType()).thenReturn(OAuth2TokenType.ACCESS_TOKEN);
        Role role = new Role(org.egov.user.domain.model.Role.builder().code("CITIZEN").name("C").tenantId("t").build());
        User authUser = User.builder().id(1L).uuid("u").userName("n").mobileNumber("9876543210")
                .type("CITIZEN").tenantId("t").active(true).roles(Set.of(role)).build();
        SecureUser secureUser = new SecureUser(authUser);
        Authentication principal = new UsernamePasswordAuthenticationToken(secureUser, null, secureUser.getAuthorities());
        when(context.getPrincipal()).thenReturn(principal);

        org.egov.user.domain.model.User domainUser = org.egov.user.domain.model.User.builder()
                .id(1L).uuid("u").username("n").mobileNumber("9876543210").tenantId("t").type(UserType.CITIZEN).active(true).build();
        when(userService.decryptUserWithContext(any(), any())).thenReturn(domainUser);

        OAuth2AccessToken token = generator.generate(context);
        assertNotNull(token);
        assertEquals(OAuth2AccessToken.TokenType.BEARER, token.getTokenType());
        verify(valueOps).set(startsWith("access_token:"), any(Map.class), eq(604800L), eq(TimeUnit.MINUTES));
    }

    @Test
    void generate_accessToken_decryptFailure_usesEncryptedUser() {
        when(context.getTokenType()).thenReturn(OAuth2TokenType.ACCESS_TOKEN);
        User authUser = User.builder().id(2L).uuid("u2").userName("enc").mobileNumber("enc|blob")
                .type("EMPLOYEE").tenantId("t").active(true).roles(Set.of()).build();
        Authentication principal = new UsernamePasswordAuthenticationToken(new SecureUser(authUser), null);
        when(context.getPrincipal()).thenReturn(principal);
        when(userService.decryptUserWithContext(any(), any())).thenThrow(new RuntimeException("fail"));

        assertNotNull(generator.generate(context));
    }

    @Test
    void generate_accessToken_noUserService() {
        generator.setUserService(null);
        when(context.getTokenType()).thenReturn(OAuth2TokenType.ACCESS_TOKEN);
        User authUser = User.builder().id(3L).uuid("u3").userName("x").type("CITIZEN").tenantId("t").active(true).build();
        when(context.getPrincipal()).thenReturn(
                new UsernamePasswordAuthenticationToken(new SecureUser(authUser), null));
        assertNotNull(generator.generate(context));
    }

    @Test
    void generate_accessToken_nonSecurePrincipal() {
        when(context.getTokenType()).thenReturn(OAuth2TokenType.ACCESS_TOKEN);
        when(context.getPrincipal()).thenReturn(new UsernamePasswordAuthenticationToken("other", null));
        assertNotNull(generator.generate(context));
    }

    @Test
    void generate_decryptSuccessStillPipeInMobile_andEmptyRoles() {
        when(context.getTokenType()).thenReturn(OAuth2TokenType.ACCESS_TOKEN);
        User authUser = User.builder().id(4L).uuid("u4").userName("pipe").mobileNumber("enc|x")
                .type("CITIZEN").tenantId("t").active(true).roles(null).build();
        when(context.getPrincipal()).thenReturn(
                new UsernamePasswordAuthenticationToken(new SecureUser(authUser), null));
        when(userService.decryptUserWithContext(any(), any())).thenReturn(
                org.egov.user.domain.model.User.builder().id(4L).uuid("u4").username("pipe")
                        .mobileNumber("still|pipe").tenantId("t").type(UserType.CITIZEN).roles(Set.of()).build());
        assertNotNull(generator.generate(context));
    }

    @Test
    void convertHelpers_nullDomainAndContract() {
        assertNull(ReflectionTestUtils.invokeMethod(generator, "convertContractToDomainUser", (Object) null));
        assertNull(ReflectionTestUtils.invokeMethod(generator, "convertToContractUser", (Object) null));
    }

    @Test
    void metadataHelpers() {
        Map<String, Object> meta = new HashMap<>();
        meta.put("userId", 1L);
        when(valueOps.get("access_token:tok")).thenReturn(meta);
        assertEquals(1L, generator.getTokenMetadata("tok").get("userId"));
        generator.revokeToken("tok");
        verify(redisTemplate).delete("access_token:tok");
    }
}