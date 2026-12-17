package org.egov.user.web.controller;

import org.egov.user.domain.model.Role;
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
class CustomAuthenticationControllerReflectionTest {

    @Mock private org.springframework.security.authentication.AuthenticationManager authenticationManager;
    @Mock private JwtEncoder jwtEncoder;
    @Mock private UserService userService;
    @Mock private RedisTemplate<String, Object> redisTemplate;
    @Mock private ValueOperations<String, Object> valueOps;
    @InjectMocks private CustomAuthenticationController controller;

    @BeforeEach
    void init() {
        ReflectionTestUtils.setField(controller, "accessTokenValidityInMinutes", 30);
        ReflectionTestUtils.setField(controller, "refreshTokenValidityInMinutes", 60);
        ReflectionTestUtils.setField(controller, "tokenFormat", "opaque");
        when(redisTemplate.opsForValue()).thenReturn(valueOps);
        doNothing().when(valueOps).set(anyString(), any(), anyLong(), any(TimeUnit.class));
    }

    @Test
    void generateOpaqueAccessToken_allRoleAndDecryptBranches() {
        org.egov.user.web.contract.auth.User authUser = org.egov.user.web.contract.auth.User.builder()
                .id(1L).uuid("u").userName("n").tenantId("pg").type("CITIZEN").active(true)
                .mobileNumber("enc|x")
                .roles(Set.of(new org.egov.user.web.contract.auth.Role("C", "CITIZEN", "pg")))
                .build();
        SecureUser secureUser = new SecureUser(authUser);
        User decrypted = User.builder().id(1L).uuid("u").username("n").tenantId("pg").type(UserType.CITIZEN)
                .mobileNumber("9999999999")
                .roles(Set.of(Role.builder().code("CITIZEN").name("C").tenantId("pg").build())).build();
        when(userService.decryptUserWithContext(any(), any())).thenReturn(decrypted);

        String token = ReflectionTestUtils.invokeMethod(controller, "generateOpaqueAccessToken", secureUser, "read");
        assertNotNull(token);

        when(userService.decryptUserWithContext(any(), any())).thenThrow(new RuntimeException("fail"));
        assertNotNull(ReflectionTestUtils.invokeMethod(controller, "generateOpaqueAccessToken", secureUser, null));
    }

    @Test
    void generateJwtTokens_withAndWithoutUser() {
        ReflectionTestUtils.setField(controller, "tokenFormat", "jwt");
        Jwt jwt = Jwt.withTokenValue("jwt-token").header("alg", "none").claim("sub", "j").build();
        when(jwtEncoder.encode(any(JwtEncoderParameters.class))).thenReturn(jwt);
        SecureUser withUser = new SecureUser(org.egov.user.web.contract.auth.User.builder()
                .id(2L).userName("j").tenantId("pg").type("EMPLOYEE").build());
        assertNotNull(ReflectionTestUtils.invokeMethod(controller, "generateJwtAccessToken", withUser, "scope"));
        assertNotNull(ReflectionTestUtils.invokeMethod(controller, "generateJwtRefreshToken", withUser));
        assertNotNull(ReflectionTestUtils.invokeMethod(controller, "generateJwtClientCredentialsToken", "read"));

        ReflectionTestUtils.setField(controller, "tokenFormat", "opaque");
        SecureUser noUser = new SecureUser(org.egov.user.web.contract.auth.User.builder().id(3L).userName("x").build());
        assertNotNull(ReflectionTestUtils.invokeMethod(controller, "generateOpaqueRefreshToken", noUser));
    }

    @Test
    void createSuccessResponse_decryptPaths() {
        org.egov.user.web.contract.auth.User enc = org.egov.user.web.contract.auth.User.builder()
                .id(4L).uuid("u4").userName("u4").tenantId("pg").type("CITIZEN").mobileNumber("1|enc").build();
        SecureUser secureUser = new SecureUser(enc);
        when(userService.decryptUserWithContext(any(), any())).thenReturn(
                User.builder().id(4L).uuid("u4").username("u4").tenantId("pg").type(UserType.CITIZEN).mobileNumber("9").build());
        @SuppressWarnings("unchecked")
        Map<String, Object> ok = ReflectionTestUtils.invokeMethod(controller, "createSuccessResponse", "a", "r", "s", secureUser);
        assertNotNull(ok.get("UserRequest"));

        when(userService.decryptUserWithContext(any(), any())).thenThrow(new RuntimeException("no"));
        @SuppressWarnings("unchecked")
        Map<String, Object> fallback = ReflectionTestUtils.invokeMethod(controller, "createSuccessResponse", "a", "r", null, secureUser);
        assertEquals(enc, fallback.get("UserRequest"));

        org.egov.user.web.contract.auth.User plain = org.egov.user.web.contract.auth.User.builder()
                .id(5L).uuid("u5").userName("u5").mobileNumber("plain").build();
        @SuppressWarnings("unchecked")
        Map<String, Object> asIs = ReflectionTestUtils.invokeMethod(controller, "createSuccessResponse", "a", "r", "s",
                new SecureUser(plain));
        assertEquals(plain, asIs.get("UserRequest"));
    }

    @Test
    void convertContractDomain_roundTripNulls() {
        org.egov.user.web.contract.auth.User contract = org.egov.user.web.contract.auth.User.builder()
                .id(6L).uuid("u6").userName("u6").type(null).roles(null).active(true).build();
        User domain = ReflectionTestUtils.invokeMethod(controller, "convertContractToDomainUser", contract);
        assertNotNull(domain);
        org.egov.user.web.contract.auth.User back = ReflectionTestUtils.invokeMethod(controller, "convertToContractUser", domain);
        assertEquals("u6", back.getUserName());
    }

    @Test
    void generateOpaqueAccessToken_pipeInMobileAndUsername() {
        org.egov.user.web.contract.auth.User authUser = org.egov.user.web.contract.auth.User.builder()
                .id(20L).uuid("u20").userName("enc|u").tenantId("pg").type("CITIZEN").active(true)
                .mobileNumber("enc|m").roles(Set.of(new org.egov.user.web.contract.auth.Role("C", "CITIZEN", "pg")))
                .build();
        User decrypted = User.builder().id(20L).uuid("u20").username("enc|u").tenantId("pg").type(UserType.CITIZEN)
                .mobileNumber("enc|m").active(true)
                .roles(Set.of(Role.builder().code("CITIZEN").name("C").tenantId("pg").build())).build();
        when(userService.decryptUserWithContext(any(), any())).thenReturn(decrypted);
        assertNotNull(ReflectionTestUtils.invokeMethod(
                controller, "generateOpaqueAccessToken", new SecureUser(authUser), "scope"));
    }

    @Test
    void convertContractDomain_withRolesAndConvertRolesNonNull() {
        org.egov.user.web.contract.auth.User contract = org.egov.user.web.contract.auth.User.builder()
                .id(15L).uuid("u15").userName("u15").type("CITIZEN").tenantId("pg").active(true)
                .roles(Set.of(new org.egov.user.web.contract.auth.Role("C", "CITIZEN", "pg"))).build();
        User domain = ReflectionTestUtils.invokeMethod(controller, "convertContractToDomainUser", contract);
        assertNotNull(domain.getRoles());
        @SuppressWarnings("unchecked")
        Set<org.egov.user.web.contract.auth.Role> mapped = ReflectionTestUtils.invokeMethod(controller, "convertRoles",
                Set.of(Role.builder().code("CITIZEN").name("C").tenantId("pg").build()));
        assertEquals(1, mapped.size());
    }

    @Test
    void tokenHelpers_nullUserBranchesAndSuccessResponseWithoutUser() {
        ReflectionTestUtils.setField(controller, "tokenFormat", "jwt");
        Jwt jwt = Jwt.withTokenValue("jwt").header("alg", "none").claim("sub", "x").build();
        when(jwtEncoder.encode(any(JwtEncoderParameters.class))).thenReturn(jwt);
        SecureUser secureUser = mock(SecureUser.class);
        when(secureUser.getUsername()).thenReturn("mockUser");
        when(secureUser.getUser()).thenReturn(null);
        assertNotNull(ReflectionTestUtils.invokeMethod(controller, "generateJwtAccessToken", secureUser, "s"));
        assertNotNull(ReflectionTestUtils.invokeMethod(controller, "generateJwtRefreshToken", secureUser));
        @SuppressWarnings("unchecked")
        Map<String, Object> noUserResponse = ReflectionTestUtils.invokeMethod(
                controller, "createSuccessResponse", "a", "r", "s", secureUser);
        assertFalse(noUserResponse.containsKey("UserRequest"));

        ReflectionTestUtils.setField(controller, "tokenFormat", "opaque");
        assertNotNull(ReflectionTestUtils.invokeMethod(controller, "generateOpaqueRefreshToken", (Object) null));
    }

    @Test
    void generateOpaqueAccessToken_secureUserWithNullContractUser() {
        SecureUser secureUser = mock(SecureUser.class);
        when(secureUser.getUser()).thenReturn(null);
        assertNotNull(ReflectionTestUtils.invokeMethod(controller, "generateOpaqueAccessToken", secureUser, "read"));
    }

    @Test
    void convertContractDomain_nullRolesBranch() {
        org.egov.user.web.contract.auth.User contract = org.egov.user.web.contract.auth.User.builder()
                .id(17L).uuid("u17").userName("u17").type("CITIZEN").tenantId("pg").active(true).roles(null).build();
        User domain = ReflectionTestUtils.invokeMethod(controller, "convertContractToDomainUser", contract);
        assertNotNull(domain.getRoles());
        assertTrue(domain.getRoles().isEmpty());
    }

    @Test
    void generateOpaqueAccessToken_decryptFailureUsesContractUserNullRoles() {
        org.egov.user.web.contract.auth.User authUser = org.egov.user.web.contract.auth.User.builder()
                .id(21L).uuid("u21").userName(null).tenantId("pg").type("CITIZEN").active(true)
                .mobileNumber("plainMobile").roles(null).build();
        when(userService.decryptUserWithContext(any(), any())).thenThrow(new RuntimeException("no decrypt"));
        assertNotNull(ReflectionTestUtils.invokeMethod(
                controller, "generateOpaqueAccessToken", new SecureUser(authUser), null));
    }

    @Test
    void generateOpaqueAccessToken_emptyRolesCollection() {
        org.egov.user.web.contract.auth.User authUser = org.egov.user.web.contract.auth.User.builder()
                .id(19L).uuid("u19").userName("u19").tenantId("pg").type("CITIZEN").active(true)
                .roles(Set.of()).build();
        assertNotNull(ReflectionTestUtils.invokeMethod(
                controller, "generateOpaqueAccessToken", new SecureUser(authUser), "scope"));
    }

    @Test
    void generateOpaqueAccessToken_mobileNullAndPlainUserNameLog() {
        org.egov.user.web.contract.auth.User authUser = org.egov.user.web.contract.auth.User.builder()
                .id(18L).uuid("u18").userName("plainName").tenantId("pg").type("CITIZEN").active(true)
                .roles(null).build();
        when(userService.decryptUserWithContext(any(), any())).thenReturn(
                User.builder().id(18L).uuid("u18").username("plainName").tenantId("pg").type(UserType.CITIZEN)
                        .active(true).roles(null).build());
        assertNotNull(ReflectionTestUtils.invokeMethod(
                controller, "generateOpaqueAccessToken", new SecureUser(authUser), "scope"));
    }

    @Test
    void generateOpaqueRefreshToken_nullNestedUser() {
        SecureUser secureUser = mock(SecureUser.class);
        when(secureUser.getUsername()).thenReturn("sub");
        when(secureUser.getUser()).thenReturn(null);
        assertNotNull(ReflectionTestUtils.invokeMethod(controller, "generateOpaqueRefreshToken", secureUser));
    }

    @Test
    void generateOpaqueAccessToken_usernameNamePipeBranch() {
        org.egov.user.web.contract.auth.User authUser = org.egov.user.web.contract.auth.User.builder()
                .id(16L).uuid("u16").userName("enc|name").tenantId("pg").type("CITIZEN").active(true)
                .mobileNumber("plainMobile").roles(Set.of()).build();
        User decrypted = User.builder().id(16L).uuid("u16").username("still|pipe").tenantId("pg").type(UserType.CITIZEN)
                .mobileNumber("9999").build();
        when(userService.decryptUserWithContext(any(), any())).thenReturn(decrypted);
        assertNotNull(ReflectionTestUtils.invokeMethod(
                controller, "generateOpaqueAccessToken", new SecureUser(authUser), null));
    }
}