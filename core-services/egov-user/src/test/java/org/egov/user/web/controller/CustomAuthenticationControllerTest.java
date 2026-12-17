package org.egov.user.web.controller;

import jakarta.servlet.http.HttpServletRequest;
import org.egov.common.contract.request.RequestInfo;
import org.egov.user.domain.model.SecureUser;
import org.egov.user.domain.model.User;
import org.egov.user.domain.model.enums.UserType;
import org.egov.user.domain.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CustomAuthenticationControllerTest {

    @Mock private AuthenticationManager authenticationManager;
    @Mock private JwtEncoder jwtEncoder;
    @Mock private UserService userService;
    @Mock private RedisTemplate<String, Object> redisTemplate;
    @Mock private ValueOperations<String, Object> valueOps;
    @Mock private HttpServletRequest request;

    @InjectMocks
    private CustomAuthenticationController controller;

    @BeforeEach
    void init() {
        ReflectionTestUtils.setField(controller, "accessTokenValidityInMinutes", 30);
        ReflectionTestUtils.setField(controller, "refreshTokenValidityInMinutes", 60);
        ReflectionTestUtils.setField(controller, "tokenFormat", "opaque");
        lenient().when(redisTemplate.opsForValue()).thenReturn(valueOps);
        lenient().doNothing().when(valueOps).set(anyString(), any(), anyLong(), any(TimeUnit.class));
        lenient().doNothing().when(userService).resetFailedLoginAttempts(any(org.egov.user.web.contract.auth.User.class));
        lenient().doNothing().when(userService).handleFailedLogin(any(), anyString(), any());
    }

    @Test
    void authenticate_unsupportedGrantType() {
        ResponseEntity<?> response = (ResponseEntity<?>) controller.authenticate(
                "refresh_token", null, null, null, null, null, null, request);
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
    }

    @Test
    void authenticate_clientCredentials() {
        ResponseEntity<?> response = (ResponseEntity<?>) controller.authenticate(
                "client_credentials", null, null, null, null, "read", null, request);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertTrue(((Map<?, ?>) response.getBody()).containsKey("access_token"));
    }

    @Test
    void authenticate_password_missingParams() {
        when(request.getParameter(anyString())).thenReturn(null);
        ResponseEntity<?> response = (ResponseEntity<?>) controller.authenticate(
                "password", null, null, null, null, null, null, request);
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
    }

    @Test
    void authenticate_password_success_opaque() {
        org.egov.user.web.contract.auth.User authUser = org.egov.user.web.contract.auth.User.builder()
                .id(1L).uuid("uuid").userName("user").tenantId("pg").type("CITIZEN").active(true)
                .roles(Set.of(new org.egov.user.web.contract.auth.Role("Citizen", "CITIZEN", "pg")))
                .build();
        SecureUser secureUser = new SecureUser(authUser);
        Authentication authentication = mock(Authentication.class);
        when(authentication.isAuthenticated()).thenReturn(true);
        when(authentication.getPrincipal()).thenReturn(secureUser);
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenReturn(authentication);
        when(request.getParameter("username")).thenReturn("user");
        when(request.getParameter("password")).thenReturn("pwd");
        when(request.getParameter("tenantId")).thenReturn("pg");
        when(request.getParameter("userType")).thenReturn("CITIZEN");
        when(request.getRemoteAddr()).thenReturn("127.0.0.1");
        User decrypted = User.builder().id(1L).uuid("uuid").username("user").name("User").tenantId("pg")
                .type(UserType.CITIZEN).active(true).mobileNumber("9999999999").build();
        when(userService.decryptUserWithContext(any(), any())).thenReturn(decrypted);

        ResponseEntity<?> response = (ResponseEntity<?>) controller.authenticate(
                "password", "user", "pwd", "pg", "CITIZEN", "read", null, request);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        verify(valueOps, atLeastOnce()).set(startsWith("access_token:"), any(), anyLong(), any(TimeUnit.class));
    }

    @Test
    void authenticate_password_badCredentials() {
        when(authenticationManager.authenticate(any())).thenThrow(new BadCredentialsException("bad"));
        when(request.getParameter("username")).thenReturn("user");
        when(request.getParameter("password")).thenReturn("pwd");
        when(request.getParameter("tenantId")).thenReturn("pg");
        when(request.getParameter("userType")).thenReturn("CITIZEN");
        when(request.getRemoteAddr()).thenReturn("127.0.0.1");
        when(userService.getUniqueUser(anyString(), anyString(), any(), any(RequestInfo.class)))
                .thenReturn(User.builder().uuid("u").username("user").tenantId("pg").type(UserType.CITIZEN).build());

        ResponseEntity<?> response = (ResponseEntity<?>) controller.authenticate(
                "password", "user", "pwd", "pg", "CITIZEN", null, null, request);
        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
    }

    @Test
    void introspect_and_revoke_opaque() {
        when(valueOps.get("access_token:tok")).thenReturn(Map.of("userId", 1));
        ResponseEntity<?> introspect = (ResponseEntity<?>) controller.introspectToken("tok", null);
        assertEquals(Boolean.TRUE, ((Map<?, ?>) introspect.getBody()).get("active"));

        when(valueOps.get("access_token:missing")).thenReturn(null);
        ResponseEntity<?> inactive = (ResponseEntity<?>) controller.introspectToken("missing", null);
        assertEquals(Boolean.FALSE, ((Map<?, ?>) inactive.getBody()).get("active"));

        ResponseEntity<?> revoke = (ResponseEntity<?>) controller.revokeToken("tok", null);
        assertEquals(HttpStatus.OK, revoke.getStatusCode());
        verify(redisTemplate).delete("access_token:tok");
    }

    @Test
    void authenticate_jwtFormatUsesEncoder() {
        ReflectionTestUtils.setField(controller, "tokenFormat", "jwt");
        org.egov.user.web.contract.auth.User authUser = org.egov.user.web.contract.auth.User.builder()
                .id(1L).uuid("uuid").userName("user").tenantId("pg").type("CITIZEN").build();
        SecureUser secureUser = new SecureUser(authUser);
        Authentication authentication = mock(Authentication.class);
        when(authentication.isAuthenticated()).thenReturn(true);
        when(authentication.getPrincipal()).thenReturn(secureUser);
        when(authenticationManager.authenticate(any())).thenReturn(authentication);
        when(jwtEncoder.encode(any(JwtEncoderParameters.class))).thenReturn(mock(Jwt.class));
        when(request.getRemoteAddr()).thenReturn("127.0.0.1");

        ResponseEntity<?> response = (ResponseEntity<?>) controller.authenticate(
                "password", "user", "pwd", "pg", "CITIZEN", "read", null, request);
        assertEquals(HttpStatus.OK, response.getStatusCode());
    }
}