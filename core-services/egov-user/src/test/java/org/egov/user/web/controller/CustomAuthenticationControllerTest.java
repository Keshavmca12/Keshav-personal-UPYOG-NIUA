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
import org.egov.user.domain.model.Role;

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

    @Test
    void authenticate_password_usesMobileNumberFallbackAndRequestParams() {
        org.egov.user.web.contract.auth.User authUser = org.egov.user.web.contract.auth.User.builder()
                .id(2L).uuid("uuid2").userName("9999888877").tenantId("pg").type("CITIZEN").active(true)
                .roles(Set.of(new org.egov.user.web.contract.auth.Role("Citizen", "CITIZEN", "pg")))
                .build();
        Authentication authentication = mock(Authentication.class);
        when(authentication.isAuthenticated()).thenReturn(true);
        when(authentication.getPrincipal()).thenReturn(new SecureUser(authUser));
        when(authenticationManager.authenticate(any())).thenReturn(authentication);
        when(request.getParameter("username")).thenReturn(null);
        when(request.getParameter("mobileNumber")).thenReturn("9999888877");
        when(request.getParameter("password")).thenReturn("pwd");
        when(request.getParameter("tenantId")).thenReturn("pg");
        when(request.getParameter("userType")).thenReturn("CITIZEN");
        when(request.getParameter("scope")).thenReturn("read");
        when(request.getParameter("isInternal")).thenReturn("false");
        when(request.getHeader("X-Forwarded-For")).thenReturn("1.2.3.4, 5.6.7.8");
        when(userService.decryptUserWithContext(any(), any())).thenReturn(
                User.builder().id(2L).uuid("uuid2").username("9999888877").tenantId("pg").type(UserType.CITIZEN).active(true)
                        .mobileNumber("9999888877").build());

        ResponseEntity<?> response = (ResponseEntity<?>) controller.authenticate(
                "password", null, null, null, null, null, null, request);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        doThrow(new RuntimeException("reset failed")).when(userService)
                .resetFailedLoginAttempts(any(org.egov.user.web.contract.auth.User.class));
        ResponseEntity<?> response2 = (ResponseEntity<?>) controller.authenticate(
                "password", "9999888877", "pwd", "pg", "CITIZEN", "read", null, request);
        assertEquals(HttpStatus.OK, response2.getStatusCode());
    }

    @Test
    void authenticate_password_invalidPrincipalAndServerError() {
        Authentication authentication = mock(Authentication.class);
        when(authentication.isAuthenticated()).thenReturn(false);
        when(authenticationManager.authenticate(any())).thenReturn(authentication);
        when(request.getRemoteAddr()).thenReturn("127.0.0.1");

        ResponseEntity<?> badType = (ResponseEntity<?>) controller.authenticate(
                "password", "user", "pwd", "pg", "CITIZEN", null, null, request);
        assertEquals(HttpStatus.UNAUTHORIZED, badType.getStatusCode());

        when(authenticationManager.authenticate(any())).thenThrow(new RuntimeException("boom"));
        ResponseEntity<?> serverError = (ResponseEntity<?>) controller.authenticate(
                "password", "user", "pwd", "pg", "CITIZEN", null, null, request);
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, serverError.getStatusCode());
    }

    @Test
    void authenticate_password_decryptFailureAndEncryptedResponse() {
        org.egov.user.web.contract.auth.User authUser = org.egov.user.web.contract.auth.User.builder()
                .id(3L).uuid("u3").userName("enc").tenantId("pg").type("CITIZEN").active(true)
                .mobileNumber("enc|cipher").roles(Set.of()).build();
        Authentication authentication = mock(Authentication.class);
        when(authentication.isAuthenticated()).thenReturn(true);
        when(authentication.getPrincipal()).thenReturn(new SecureUser(authUser));
        when(authenticationManager.authenticate(any())).thenReturn(authentication);
        when(request.getRemoteAddr()).thenReturn("9.9.9.9");
        when(request.getHeader("X-Real-IP")).thenReturn("10.0.0.1");
        when(userService.decryptUserWithContext(any(), any())).thenThrow(new RuntimeException("decrypt fail"));

        ResponseEntity<?> response = (ResponseEntity<?>) controller.authenticate(
                "password", "enc", "pwd", "pg", "CITIZEN", "read", null, request);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        Map<?, ?> body = (Map<?, ?>) response.getBody();
        assertNotNull(body.get("UserRequest"));
    }

    @Test
    void authenticate_password_responseDecryptsEncryptedUser() {
        org.egov.user.web.contract.auth.User authUser = org.egov.user.web.contract.auth.User.builder()
                .id(4L).uuid("u4").userName("u4").tenantId("pg").type("CITIZEN").active(true)
                .mobileNumber("plain|pipe").build();
        Authentication authentication = mock(Authentication.class);
        when(authentication.isAuthenticated()).thenReturn(true);
        when(authentication.getPrincipal()).thenReturn(new SecureUser(authUser));
        when(authenticationManager.authenticate(any())).thenReturn(authentication);
        when(request.getRemoteAddr()).thenReturn("127.0.0.1");
        User decrypted = User.builder().id(4L).uuid("u4").username("u4").tenantId("pg").type(UserType.CITIZEN)
                .mobileNumber("9999000000").build();
        when(userService.decryptUserWithContext(any(), any())).thenReturn(decrypted);

        ResponseEntity<?> response = (ResponseEntity<?>) controller.authenticate(
                "password", "u4", "pwd", "pg", "CITIZEN", null, null, request);
        assertEquals(HttpStatus.OK, response.getStatusCode());
    }

    @Test
    void authenticate_badCredentials_handleFailedLoginLookupFails() {
        when(authenticationManager.authenticate(any())).thenThrow(new BadCredentialsException("bad"));
        when(request.getParameter("username")).thenReturn("user");
        when(request.getParameter("password")).thenReturn("pwd");
        when(request.getParameter("tenantId")).thenReturn("pg");
        when(request.getParameter("userType")).thenReturn("CITIZEN");
        when(request.getRemoteAddr()).thenReturn("127.0.0.1");
        when(userService.getUniqueUser(anyString(), anyString(), any(), any(RequestInfo.class)))
                .thenThrow(new RuntimeException("lookup failed"));

        ResponseEntity<?> response = (ResponseEntity<?>) controller.authenticate(
                "password", "user", "pwd", "pg", "CITIZEN", null, null, request);
        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
    }

    @Test
    void clientCredentials_jwtFormat() {
        ReflectionTestUtils.setField(controller, "tokenFormat", "jwt");
        when(jwtEncoder.encode(any(JwtEncoderParameters.class))).thenReturn(mock(Jwt.class));
        ResponseEntity<?> response = (ResponseEntity<?>) controller.authenticate(
                "client_credentials", null, null, null, null, null, null, request);
        assertEquals(HttpStatus.OK, response.getStatusCode());
    }

    @Test
    void clientCredentials_opaqueWhenRedisThrows() {
        ReflectionTestUtils.setField(controller, "tokenFormat", "opaque");
        doThrow(new RuntimeException("redis down")).when(valueOps)
                .set(anyString(), any(), anyLong(), any(TimeUnit.class));
        ResponseEntity<?> response = (ResponseEntity<?>) controller.authenticate(
                "client_credentials", null, null, null, null, "read", null, request);
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
    }

    @Test
    void jwtGrant_and_refreshPaths() {
        ReflectionTestUtils.setField(controller, "tokenFormat", "jwt");
        org.egov.user.web.contract.auth.User authUser = org.egov.user.web.contract.auth.User.builder()
                .id(5L).uuid("u5").userName("jwtUser").tenantId("pg").type("CITIZEN").build();
        Authentication authentication = mock(Authentication.class);
        when(authentication.isAuthenticated()).thenReturn(true);
        when(authentication.getPrincipal()).thenReturn(new SecureUser(authUser));
        when(authenticationManager.authenticate(any())).thenReturn(authentication);
        when(jwtEncoder.encode(any(JwtEncoderParameters.class))).thenReturn(mock(Jwt.class));
        when(request.getRemoteAddr()).thenReturn("127.0.0.1");

        ResponseEntity<?> response = (ResponseEntity<?>) controller.authenticate(
                "password", "jwtUser", "pwd", "pg", "CITIZEN", "read", null, request);
        assertEquals(HttpStatus.OK, response.getStatusCode());

        ResponseEntity<?> introspectJwt = (ResponseEntity<?>) controller.introspectToken("jwt-token", null);
        assertEquals(Boolean.FALSE, ((Map<?, ?>) introspectJwt.getBody()).get("active"));

        ResponseEntity<?> revokeJwt = (ResponseEntity<?>) controller.revokeToken("jwt-token", null);
        assertEquals(HttpStatus.OK, revokeJwt.getStatusCode());
    }

    @Test
    void introspect_refreshToken_and_errors() {
        when(valueOps.get("refresh_token:rt")).thenReturn(Map.of("tokenType", "refresh_token"));
        ResponseEntity<?> refresh = (ResponseEntity<?>) controller.introspectToken("rt", "refresh_token");
        assertEquals(Boolean.TRUE, ((Map<?, ?>) refresh.getBody()).get("active"));

        when(valueOps.get(startsWith("access_token:"))).thenThrow(new RuntimeException("redis"));
        ResponseEntity<?> failed = (ResponseEntity<?>) controller.introspectToken("bad", null);
        assertEquals(Boolean.FALSE, ((Map<?, ?>) failed.getBody()).get("active"));

        ResponseEntity<?> revokeRefresh = (ResponseEntity<?>) controller.revokeToken("rt2", "refresh_token");
        assertEquals(HttpStatus.OK, revokeRefresh.getStatusCode());
        verify(redisTemplate).delete("refresh_token:rt2");
    }

    @Test
    void revoke_opaqueFailure() {
        doThrow(new RuntimeException("delete failed")).when(redisTemplate).delete(anyString());
        ResponseEntity<?> response = (ResponseEntity<?>) controller.revokeToken("tok", null);
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
    }

    @Test
    void convertHelpers_coverNullBranches() {
        assertNull(ReflectionTestUtils.invokeMethod(controller, "convertContractToDomainUser", (Object) null));
        assertNull(ReflectionTestUtils.invokeMethod(controller, "convertToContractUser", (Object) null));
        assertEquals(0, ((Set<?>) ReflectionTestUtils.invokeMethod(controller, "convertRoles", (Object) null)).size());
    }

    @Test
    void authenticate_topLevelServerError() {
        when(authenticationManager.authenticate(any())).thenThrow(new IllegalStateException("unexpected"));
        ResponseEntity<?> response = (ResponseEntity<?>) controller.authenticate(
                "password", "user", "pwd", "pg", "CITIZEN", null, null, request);
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
    }

    @Test
    void authenticate_password_invalidSecureUserPrincipal() {
        Authentication authentication = mock(Authentication.class);
        when(authentication.isAuthenticated()).thenReturn(true);
        when(authentication.getPrincipal()).thenReturn("not-a-secure-user");
        when(authenticationManager.authenticate(any())).thenReturn(authentication);
        when(request.getRemoteAddr()).thenReturn("127.0.0.1");

        ResponseEntity<?> response = (ResponseEntity<?>) controller.authenticate(
                "password", "user", "pwd", "pg", "CITIZEN", null, null, request);
        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
    }

    @Test
    void authenticate_password_mobileNumberOnlyParam() {
        when(request.getParameter("username")).thenReturn(null);
        when(request.getParameter("mobileNumber")).thenReturn("7777777777");
        when(request.getParameter("password")).thenReturn("pwd");
        when(request.getParameter("tenantId")).thenReturn("pg");
        when(request.getParameter("userType")).thenReturn("CITIZEN");
        when(request.getRemoteAddr()).thenReturn("127.0.0.1");
        org.egov.user.web.contract.auth.User authUser = org.egov.user.web.contract.auth.User.builder()
                .id(8L).uuid("u8").userName("7777777777").tenantId("pg").type("CITIZEN").active(true).roles(null).build();
        Authentication authentication = mock(Authentication.class);
        when(authentication.isAuthenticated()).thenReturn(true);
        when(authentication.getPrincipal()).thenReturn(new SecureUser(authUser));
        when(authenticationManager.authenticate(any())).thenReturn(authentication);
        when(userService.decryptUserWithContext(any(), any())).thenReturn(
                User.builder().id(8L).uuid("u8").username("7777777777").tenantId("pg").type(UserType.CITIZEN).roles(null).build());

        ResponseEntity<?> response = (ResponseEntity<?>) controller.authenticate(
                "password", null, null, null, null, null, null, request);
        assertEquals(HttpStatus.OK, response.getStatusCode());
    }

    @Test
    void authenticate_password_storesRolesAndDecryptsResponseUser() {
        org.egov.user.web.contract.auth.User authUser = org.egov.user.web.contract.auth.User.builder()
                .id(9L).uuid("u9").userName("u9").tenantId("pg").type("CITIZEN").active(true)
                .mobileNumber("secret|enc").roles(Set.of(new org.egov.user.web.contract.auth.Role("Citizen", "CITIZEN", "pg")))
                .build();
        Authentication authentication = mock(Authentication.class);
        when(authentication.isAuthenticated()).thenReturn(true);
        when(authentication.getPrincipal()).thenReturn(new SecureUser(authUser));
        when(authenticationManager.authenticate(any())).thenReturn(authentication);
        when(request.getRemoteAddr()).thenReturn("127.0.0.1");
        when(request.getParameter("isInternal")).thenReturn("true");
        User decrypted = User.builder().id(9L).uuid("u9").username("u9").tenantId("pg").type(UserType.CITIZEN)
                .mobileNumber("9000000000")
                .roles(Set.of(Role.builder().code("CITIZEN").name("Citizen").tenantId("pg").build()))
                .build();
        when(userService.decryptUserWithContext(any(), any())).thenReturn(decrypted);

        ResponseEntity<?> response = (ResponseEntity<?>) controller.authenticate(
                "password", "u9", "pwd", "pg", "CITIZEN", "read", null, request);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(((Map<?, ?>) response.getBody()).get("UserRequest"));
    }

    @Test
    void authenticate_password_decryptFailsInRedisSucceedsInResponse() {
        org.egov.user.web.contract.auth.User authUser = org.egov.user.web.contract.auth.User.builder()
                .id(10L).uuid("u10").userName("u10").tenantId("pg").type("CITIZEN").active(true)
                .mobileNumber("enc|val").build();
        Authentication authentication = mock(Authentication.class);
        when(authentication.isAuthenticated()).thenReturn(true);
        when(authentication.getPrincipal()).thenReturn(new SecureUser(authUser));
        when(authenticationManager.authenticate(any())).thenReturn(authentication);
        when(request.getRemoteAddr()).thenReturn("127.0.0.1");
        User decrypted = User.builder().id(10L).uuid("u10").username("u10").tenantId("pg").type(UserType.CITIZEN)
                .active(true).mobileNumber("1111111111").build();
        when(userService.decryptUserWithContext(any(), any()))
                .thenThrow(new RuntimeException("store decrypt fail"))
                .thenReturn(decrypted);

        ResponseEntity<?> response = (ResponseEntity<?>) controller.authenticate(
                "password", "u10", "pwd", "pg", "CITIZEN", null, null, request);
        assertEquals(HttpStatus.OK, response.getStatusCode());
    }

    @Test
    void authenticate_password_secureUserMissingUuidSkipsReset() {
        org.egov.user.web.contract.auth.User authUser = org.egov.user.web.contract.auth.User.builder()
                .id(11L).userName("u11").tenantId("pg").type("CITIZEN").active(true).build();
        Authentication authentication = mock(Authentication.class);
        when(authentication.isAuthenticated()).thenReturn(true);
        when(authentication.getPrincipal()).thenReturn(new SecureUser(authUser));
        when(authenticationManager.authenticate(any())).thenReturn(authentication);
        when(request.getRemoteAddr()).thenReturn("127.0.0.1");

        ResponseEntity<?> response = (ResponseEntity<?>) controller.authenticate(
                "password", "u11", "pwd", "pg", "CITIZEN", null, null, request);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        verify(userService, never()).resetFailedLoginAttempts(any(org.egov.user.web.contract.auth.User.class));
    }

    @Test
    void authenticate_badCredentials_usesForwardedForIp() {
        when(request.getHeader("X-Forwarded-For")).thenReturn("198.51.100.10, 10.0.0.1");
        when(authenticationManager.authenticate(any())).thenThrow(new BadCredentialsException("bad"));
        when(request.getParameter("username")).thenReturn("user");
        when(request.getParameter("password")).thenReturn("pwd");
        when(request.getParameter("tenantId")).thenReturn("pg");
        when(request.getParameter("userType")).thenReturn("CITIZEN");
        when(request.getHeader("X-Real-IP")).thenReturn("203.0.113.9");
        when(userService.getUniqueUser(anyString(), anyString(), any(), any(RequestInfo.class)))
                .thenReturn(User.builder().uuid("u").username("user").tenantId("pg").type(UserType.CITIZEN).build());

        ResponseEntity<?> response = (ResponseEntity<?>) controller.authenticate(
                "password", "user", "pwd", "pg", "CITIZEN", null, null, request);
        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
        verify(userService).handleFailedLogin(any(), eq("198.51.100.10"), any());
    }

    @Test
    void authenticate_clientCredentials_nullScope() {
        ResponseEntity<?> response = (ResponseEntity<?>) controller.authenticate(
                "client_credentials", null, null, null, null, null, null, request);
        assertEquals(HttpStatus.OK, response.getStatusCode());
    }

    @Test
    void opaqueToken_nullUserOnSecureUser_andPlainMobileInResponse() {
        org.egov.user.web.contract.auth.User authUser = org.egov.user.web.contract.auth.User.builder()
                .id(12L).uuid("u12").userName("plainUser").tenantId("pg").type("CITIZEN").active(true)
                .mobileNumber("9000000012").roles(Set.of()).build();
        Authentication authentication = mock(Authentication.class);
        when(authentication.isAuthenticated()).thenReturn(true);
        when(authentication.getPrincipal()).thenReturn(new SecureUser(authUser));
        when(authenticationManager.authenticate(any())).thenReturn(authentication);
        when(request.getRemoteAddr()).thenReturn("127.0.0.1");
        when(userService.decryptUserWithContext(any(), any())).thenReturn(
                User.builder().id(12L).uuid("u12").username("plainUser").tenantId("pg").type(UserType.CITIZEN)
                        .mobileNumber("9000000012").build());

        ResponseEntity<?> response = (ResponseEntity<?>) controller.authenticate(
                "password", "plainUser", "pwd", "pg", "CITIZEN", null, null, request);
        assertEquals(HttpStatus.OK, response.getStatusCode());
    }

    @Test
    void opaqueToken_emptyRolesListBranch() {
        org.egov.user.web.contract.auth.User authUser = org.egov.user.web.contract.auth.User.builder()
                .id(13L).uuid("u13").userName("u13").tenantId("pg").type("CITIZEN").active(true)
                .roles(null).build();
        Authentication authentication = mock(Authentication.class);
        when(authentication.isAuthenticated()).thenReturn(true);
        when(authentication.getPrincipal()).thenReturn(new SecureUser(authUser));
        when(authenticationManager.authenticate(any())).thenReturn(authentication);
        when(request.getRemoteAddr()).thenReturn("127.0.0.1");
        when(userService.decryptUserWithContext(any(), any())).thenReturn(
                User.builder().id(13L).uuid("u13").username("u13").tenantId("pg").type(UserType.CITIZEN).roles(null).build());

        ResponseEntity<?> response = (ResponseEntity<?>) controller.authenticate(
                "password", "u13", "pwd", "pg", "CITIZEN", "scope", null, request);
        assertEquals(HttpStatus.OK, response.getStatusCode());
    }

    @Test
    void getClientIpAddress_remoteAddrOnly() {
        when(request.getHeader("X-Forwarded-For")).thenReturn(null);
        when(request.getHeader("X-Real-IP")).thenReturn("");
        when(request.getRemoteAddr()).thenReturn("203.0.113.5");
        when(authenticationManager.authenticate(any())).thenThrow(new BadCredentialsException("bad"));
        when(request.getParameter("username")).thenReturn("user");
        when(request.getParameter("password")).thenReturn("pwd");
        when(request.getParameter("tenantId")).thenReturn("pg");
        when(request.getParameter("userType")).thenReturn("CITIZEN");
        when(userService.getUniqueUser(anyString(), anyString(), any(), any(RequestInfo.class)))
                .thenReturn(User.builder().uuid("u").username("user").tenantId("pg").type(UserType.CITIZEN).build());

        ResponseEntity<?> response = (ResponseEntity<?>) controller.authenticate(
                "password", "user", "pwd", "pg", "CITIZEN", null, null, request);
        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
        verify(userService).handleFailedLogin(any(), eq("203.0.113.5"), any());
    }

    @Test
    void authenticate_password_missingOnlyPassword() {
        when(request.getParameter("username")).thenReturn("user");
        when(request.getParameter("password")).thenReturn(null);
        when(request.getParameter("tenantId")).thenReturn("pg");
        when(request.getParameter("userType")).thenReturn("CITIZEN");
        ResponseEntity<?> response = (ResponseEntity<?>) controller.authenticate(
                "password", "user", null, "pg", "CITIZEN", null, null, request);
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
    }

    @Test
    void authenticate_password_missingOnlyUserType() {
        when(request.getParameter("username")).thenReturn("user");
        when(request.getParameter("password")).thenReturn("pwd");
        when(request.getParameter("tenantId")).thenReturn("pg");
        when(request.getParameter("userType")).thenReturn(null);
        ResponseEntity<?> response = (ResponseEntity<?>) controller.authenticate(
                "password", "user", "pwd", "pg", null, null, null, request);
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
    }

    @Test
    void authenticate_password_nullUserOnSecureUserSkipsUserBlock() {
        SecureUser principal = mock(SecureUser.class);
        when(principal.getUser()).thenReturn(null);
        when(principal.getUsername()).thenReturn("u22");
        Authentication authentication = mock(Authentication.class);
        when(authentication.isAuthenticated()).thenReturn(true);
        when(authentication.getPrincipal()).thenReturn(principal);
        when(authenticationManager.authenticate(any())).thenReturn(authentication);
        ResponseEntity<?> response = (ResponseEntity<?>) controller.authenticate(
                "password", "u22", "pwd", "pg", "CITIZEN", null, null, request);
        assertEquals(HttpStatus.OK, response.getStatusCode());
    }

    @Test
    void authenticate_password_missingOnlyTenantId() {
        when(request.getParameter(anyString())).thenReturn(null);
        ResponseEntity<?> response = (ResponseEntity<?>) controller.authenticate(
                "password", "user", "pwd", null, "CITIZEN", null, null, request);
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
    }

    @Test
    void authenticate_password_nullSecureUserOnPrincipal() {
        org.egov.user.web.contract.auth.User authUser = org.egov.user.web.contract.auth.User.builder()
                .id(20L).userName("noUuid").tenantId("pg").type("CITIZEN").active(true).build();
        Authentication authentication = mock(Authentication.class);
        when(authentication.isAuthenticated()).thenReturn(true);
        when(authentication.getPrincipal()).thenReturn(new SecureUser(authUser));
        when(authenticationManager.authenticate(any())).thenReturn(authentication);
        when(request.getRemoteAddr()).thenReturn("127.0.0.1");

        ResponseEntity<?> response = (ResponseEntity<?>) controller.authenticate(
                "password", "noUuid", "pwd", "pg", "CITIZEN", null, null, request);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        verify(userService, never()).resetFailedLoginAttempts(any(org.egov.user.web.contract.auth.User.class));
    }

    @Test
    void authenticate_badCredentials_usesXRealIpWhenForwardedForAbsent() {
        when(request.getHeader("X-Forwarded-For")).thenReturn("");
        when(request.getHeader("X-Real-IP")).thenReturn("198.18.0.2");
        when(authenticationManager.authenticate(any())).thenThrow(new BadCredentialsException("bad"));
        when(request.getParameter("username")).thenReturn("user");
        when(request.getParameter("password")).thenReturn("pwd");
        when(request.getParameter("tenantId")).thenReturn("pg");
        when(request.getParameter("userType")).thenReturn("CITIZEN");
        when(userService.getUniqueUser(anyString(), anyString(), any(), any(RequestInfo.class)))
                .thenReturn(User.builder().uuid("u").username("user").tenantId("pg").type(UserType.CITIZEN).build());

        ResponseEntity<?> response = (ResponseEntity<?>) controller.authenticate(
                "password", "user", "pwd", "pg", "CITIZEN", null, null, request);
        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
        verify(userService).handleFailedLogin(any(), eq("198.18.0.2"), any());
    }

    @Test
    void authenticate_password_requestParamUsernameSkipsMobileLookup() {
        when(request.getParameter("username")).thenReturn("fromReq");
        when(request.getParameter("password")).thenReturn("pwd");
        when(request.getParameter("tenantId")).thenReturn("pg");
        when(request.getParameter("userType")).thenReturn("CITIZEN");
        when(request.getRemoteAddr()).thenReturn("127.0.0.1");
        org.egov.user.web.contract.auth.User authUser = org.egov.user.web.contract.auth.User.builder()
                .id(23L).uuid("u23").userName("fromReq").tenantId("pg").type("CITIZEN").active(true).build();
        Authentication authentication = mock(Authentication.class);
        when(authentication.isAuthenticated()).thenReturn(true);
        when(authentication.getPrincipal()).thenReturn(new SecureUser(authUser));
        when(authenticationManager.authenticate(any())).thenReturn(authentication);

        ResponseEntity<?> response = (ResponseEntity<?>) controller.authenticate(
                "password", null, null, null, null, null, null, request);
        assertEquals(HttpStatus.OK, response.getStatusCode());
    }

    @Test
    void authenticate_password_usernameProvidedSkipsMobileFallback() {
        when(request.getParameter("mobileNumber")).thenReturn("1111111111");
        org.egov.user.web.contract.auth.User authUser = org.egov.user.web.contract.auth.User.builder()
                .id(21L).uuid("u21").userName("direct").tenantId("pg").type("CITIZEN").active(true).build();
        Authentication authentication = mock(Authentication.class);
        when(authentication.isAuthenticated()).thenReturn(true);
        when(authentication.getPrincipal()).thenReturn(new SecureUser(authUser));
        when(authenticationManager.authenticate(any())).thenReturn(authentication);
        when(request.getRemoteAddr()).thenReturn("127.0.0.1");

        ResponseEntity<?> response = (ResponseEntity<?>) controller.authenticate(
                "password", "direct", "pwd", "pg", "CITIZEN", null, null, request);
        assertEquals(HttpStatus.OK, response.getStatusCode());
    }

    @Test
    void jwtRefreshAndClientCredentials_userNullBranches() {
        ReflectionTestUtils.setField(controller, "tokenFormat", "jwt");
        org.egov.user.web.contract.auth.User authUser = org.egov.user.web.contract.auth.User.builder()
                .id(14L).userName("jwtU").tenantId("pg").type("CITIZEN").build();
        Authentication authentication = mock(Authentication.class);
        when(authentication.isAuthenticated()).thenReturn(true);
        when(authentication.getPrincipal()).thenReturn(new SecureUser(authUser));
        when(authenticationManager.authenticate(any())).thenReturn(authentication);
        when(jwtEncoder.encode(any(JwtEncoderParameters.class))).thenReturn(mock(Jwt.class));
        when(request.getRemoteAddr()).thenReturn("127.0.0.1");

        ResponseEntity<?> response = (ResponseEntity<?>) controller.authenticate(
                "password", "jwtU", "pwd", "pg", "CITIZEN", null, null, request);
        assertEquals(HttpStatus.OK, response.getStatusCode());
    }
}