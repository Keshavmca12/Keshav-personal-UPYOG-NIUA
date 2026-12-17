package org.egov.user.security.oauth2.custom;

import org.egov.user.domain.model.SecureUser;
import org.egov.user.web.contract.auth.Role;
import org.egov.user.web.contract.auth.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.server.authorization.OAuth2TokenType;
import org.springframework.security.oauth2.server.authorization.token.JwtEncodingContext;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Set;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class CustomTokenEnhancerTest {

    private final CustomTokenEnhancer enhancer = new CustomTokenEnhancer();

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(enhancer, "optimizeTokenSize", true);
    }

    @Test
    void customize_skipsNonAccessToken() {
        JwtEncodingContext context = mock(JwtEncodingContext.class);
        when(context.getTokenType()).thenReturn(OAuth2TokenType.REFRESH_TOKEN);
        enhancer.customize(context);
        verify(context, never()).getClaims();
    }

    @Test
    void customize_clientCredentials() {
        JwtEncodingContext context = mock(JwtEncodingContext.class);
        when(context.getTokenType()).thenReturn(OAuth2TokenType.ACCESS_TOKEN);
        when(context.getAuthorizationGrantType()).thenReturn(AuthorizationGrantType.CLIENT_CREDENTIALS);
        JwtClaimsSet.Builder claims = mock(JwtClaimsSet.Builder.class, RETURNS_SELF);
        when(context.getClaims()).thenReturn(claims);
        when(claims.claim(anyString(), any())).thenReturn(claims);

        enhancer.customize(context);
        verify(claims, atLeastOnce()).claim(eq("grant_type"), eq("client_credentials"));
    }

    @Test
    void customize_userGrant_optimized() {
        JwtEncodingContext context = mock(JwtEncodingContext.class);
        when(context.getTokenType()).thenReturn(OAuth2TokenType.ACCESS_TOKEN);
        when(context.getAuthorizationGrantType()).thenReturn(AuthorizationGrantType.AUTHORIZATION_CODE);
        Role role = new Role(org.egov.user.domain.model.Role.builder().code("R").name("N").tenantId("t").build());
        User authUser = User.builder().id(1L).uuid("u").userName("n").name("Name").tenantId("t").type("CITIZEN")
                .active(true).roles(Set.of(role)).build();
        SecureUser secureUser = new SecureUser(authUser);
        when(context.getPrincipal()).thenReturn(new UsernamePasswordAuthenticationToken(secureUser, null));

        JwtClaimsSet.Builder claims = mock(JwtClaimsSet.Builder.class, RETURNS_SELF);
        when(context.getClaims()).thenReturn(claims);
        when(claims.claim(anyString(), any())).thenReturn(claims);

        enhancer.customize(context);
        verify(claims).claim(eq("UserRequest"), any());
        verify(claims).claim(eq("tenantId"), eq("t"));
    }

    @Test
    void customize_userGrant_fullUser_whenNotOptimized() {
        ReflectionTestUtils.setField(enhancer, "optimizeTokenSize", false);
        JwtEncodingContext context = mock(JwtEncodingContext.class);
        when(context.getTokenType()).thenReturn(OAuth2TokenType.ACCESS_TOKEN);
        when(context.getAuthorizationGrantType()).thenReturn(AuthorizationGrantType.PASSWORD);
        User authUser = User.builder().id(2L).uuid("u2").userName("u2").tenantId("t").type("CITIZEN").active(true).build();
        when(context.getPrincipal()).thenReturn(
                new UsernamePasswordAuthenticationToken(new SecureUser(authUser), null));
        JwtClaimsSet.Builder claims = mock(JwtClaimsSet.Builder.class, RETURNS_SELF);
        when(context.getClaims()).thenReturn(claims);
        when(claims.claim(anyString(), any())).thenReturn(claims);

        enhancer.customize(context);
        verify(claims).claim(eq("UserRequest"), eq(authUser));
    }

    @Test
    void customize_nonSecureUserPrincipal() {
        JwtEncodingContext context = mock(JwtEncodingContext.class);
        when(context.getTokenType()).thenReturn(OAuth2TokenType.ACCESS_TOKEN);
        when(context.getAuthorizationGrantType()).thenReturn(AuthorizationGrantType.AUTHORIZATION_CODE);
        when(context.getPrincipal()).thenReturn(new UsernamePasswordAuthenticationToken("plain", null));
        JwtClaimsSet.Builder claims = mock(JwtClaimsSet.Builder.class, RETURNS_SELF);
        when(context.getClaims()).thenReturn(claims);
        when(claims.claim(anyString(), any())).thenReturn(claims);

        enhancer.customize(context);
        verify(claims).claim(eq("grant_type"), eq("client_credentials"));
    }
}