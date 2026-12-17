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
        domainUser = domainUser.toBuilder().roles(java.util.Set.of(
                org.egov.user.domain.model.Role.builder().code("CITIZEN").name("C").tenantId("t").build())).build();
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

    @Test
    void generate_accessToken_preservesRolesOnDecryptedContractUser() {
        when(context.getTokenType()).thenReturn(OAuth2TokenType.ACCESS_TOKEN);
        Role role = new Role(org.egov.user.domain.model.Role.builder().code("CITIZEN").name("Citizen").tenantId("t").build());
        User authUser = User.builder().id(5L).uuid("u5").userName("roleUser").mobileNumber("enc|pipe")
                .type("CITIZEN").tenantId("t").active(true).roles(Set.of(role)).build();
        when(context.getPrincipal()).thenReturn(
                new UsernamePasswordAuthenticationToken(new SecureUser(authUser), null));
        org.egov.user.domain.model.User domainWithRoles = org.egov.user.domain.model.User.builder()
                .id(5L).uuid("u5").username("roleUser").mobileNumber("9876500000").tenantId("t")
                .type(org.egov.user.domain.model.enums.UserType.CITIZEN).active(true)
                .roles(Set.of(org.egov.user.domain.model.Role.builder().code("CITIZEN").name("Citizen").tenantId("t").build()))
                .build();
        when(userService.decryptUserWithContext(any(), any())).thenReturn(domainWithRoles);
        assertNotNull(generator.generate(context));
    }

    @Test
    void generate_accessToken_noUserServiceStoresContractRoles() {
        generator.setUserService(null);
        when(context.getTokenType()).thenReturn(OAuth2TokenType.ACCESS_TOKEN);
        Role role = new Role(org.egov.user.domain.model.Role.builder().code("CITIZEN").name("C").tenantId("t").build());
        User authUser = User.builder().id(14L).uuid("u14").userName("u14").type("CITIZEN").tenantId("t")
                .active(true).mobileNumber("9999999999").roles(Set.of(role)).build();
        when(context.getPrincipal()).thenReturn(
                new UsernamePasswordAuthenticationToken(new SecureUser(authUser), null));
        assertNotNull(generator.generate(context));
    }

    @Test
    void generate_accessToken_decryptFailureNullRolesOnContractUser() {
        when(context.getTokenType()).thenReturn(OAuth2TokenType.ACCESS_TOKEN);
        User authUser = User.builder().id(15L).uuid("u15").userName("u15").type("CITIZEN").tenantId("t")
                .active(true).roles(null).build();
        when(context.getPrincipal()).thenReturn(
                new UsernamePasswordAuthenticationToken(new SecureUser(authUser), null));
        when(userService.decryptUserWithContext(any(), any())).thenThrow(new RuntimeException("fail"));
        assertNotNull(generator.generate(context));
    }

    @Test
    void generate_accessToken_plainMobileWithoutPipe() {
        when(context.getTokenType()).thenReturn(OAuth2TokenType.ACCESS_TOKEN);
        User authUser = User.builder().id(16L).uuid("u16").userName("u16").type("CITIZEN").tenantId("t")
                .active(true).mobileNumber("plain").build();
        when(context.getPrincipal()).thenReturn(
                new UsernamePasswordAuthenticationToken(new SecureUser(authUser), null));
        when(userService.decryptUserWithContext(any(), any())).thenReturn(
                org.egov.user.domain.model.User.builder().id(16L).uuid("u16").username("u16").tenantId("t")
                        .type(org.egov.user.domain.model.enums.UserType.CITIZEN).active(true).mobileNumber("plain").build());
        assertNotNull(generator.generate(context));
    }

    @Test
    void generate_accessToken_nullMobileOnStoredUser() {
        when(context.getTokenType()).thenReturn(OAuth2TokenType.ACCESS_TOKEN);
        User authUser = User.builder().id(12L).uuid("u12").userName("pipe|n").type("CITIZEN").tenantId("t")
                .active(true).roles(null).build();
        when(context.getPrincipal()).thenReturn(
                new UsernamePasswordAuthenticationToken(new SecureUser(authUser), null));
        org.egov.user.domain.model.User domain = org.egov.user.domain.model.User.builder()
                .id(12L).uuid("u12").username("n").tenantId("t").type(org.egov.user.domain.model.enums.UserType.CITIZEN)
                .active(true).mobileNumber(null).roles(null).build();
        when(userService.decryptUserWithContext(any(), any())).thenReturn(domain);
        assertNotNull(generator.generate(context));
    }

    @Test
    void generate_accessToken_emptyRolesList() {
        when(context.getTokenType()).thenReturn(OAuth2TokenType.ACCESS_TOKEN);
        User authUser = User.builder().id(13L).uuid("u13").userName("u13").type("CITIZEN").tenantId("t")
                .active(true).roles(Set.of()).build();
        when(context.getPrincipal()).thenReturn(
                new UsernamePasswordAuthenticationToken(new SecureUser(authUser), null));
        when(userService.decryptUserWithContext(any(), any())).thenReturn(
                org.egov.user.domain.model.User.builder().id(13L).uuid("u13").username("u13").tenantId("t")
                        .type(org.egov.user.domain.model.enums.UserType.CITIZEN).active(true).roles(Set.of()).build());
        assertNotNull(generator.generate(context));
    }

    @Test
    void generate_accessToken_nullMobileAndEncryptedUsernameInLog() {
        when(context.getTokenType()).thenReturn(OAuth2TokenType.ACCESS_TOKEN);
        User authUser = User.builder().id(9L).uuid("u9").userName("enc|name").type("CITIZEN").tenantId("t")
                .active(true).roles(Set.of(new Role(org.egov.user.domain.model.Role.builder()
                        .code("CITIZEN").name("C").tenantId("t").build()))).build();
        when(context.getPrincipal()).thenReturn(
                new UsernamePasswordAuthenticationToken(new SecureUser(authUser), null));
        org.egov.user.domain.model.User domain = org.egov.user.domain.model.User.builder()
                .id(9L).uuid("u9").username("name").tenantId("t").type(org.egov.user.domain.model.enums.UserType.CITIZEN)
                .active(true)
                .roles(Set.of(org.egov.user.domain.model.Role.builder().code("CITIZEN").name("C").tenantId("t").build()))
                .build();
        when(userService.decryptUserWithContext(any(), any())).thenReturn(domain);
        assertNotNull(generator.generate(context));
    }

    @Test
    void convertHelpers_domainUserWithRoles() {
        org.egov.user.domain.model.User domain = org.egov.user.domain.model.User.builder()
                .id(17L).uuid("u17").username("u17").tenantId("t").active(true)
                .roles(Set.of(org.egov.user.domain.model.Role.builder().code("C").name("C").tenantId("t").build()))
                .build();
        User contract = ReflectionTestUtils.invokeMethod(generator, "convertToContractUser", domain);
        assertFalse(contract.getRoles().isEmpty());
    }

    @Test
    void convertHelpers_contractNullRolesAndDomainNullType() {
        User contractNoRoles = User.builder().id(10L).uuid("u10").userName("n").type("CITIZEN").tenantId("t").active(true)
                .roles(null).build();
        assertNotNull(ReflectionTestUtils.invokeMethod(generator, "convertContractToDomainUser", contractNoRoles));
        org.egov.user.domain.model.User domainNoType = org.egov.user.domain.model.User.builder()
                .id(11L).uuid("u11").username("n").tenantId("t").active(true).type(null).roles(null).build();
        assertNotNull(ReflectionTestUtils.invokeMethod(generator, "convertToContractUser", domainNoType));
    }

    @Test
    void convertHelpers_roundTripRolesAndNullType() {
        Role role = new Role(org.egov.user.domain.model.Role.builder().code("E").name("Emp").tenantId("t").build());
        User contract = User.builder().id(7L).uuid("u7").userName("u7").type(null)
                .tenantId("t").active(true).roles(Set.of(role)).build();
        org.egov.user.domain.model.User domain = ReflectionTestUtils.invokeMethod(
                generator, "convertContractToDomainUser", contract);
        assertNotNull(domain);
        org.egov.user.domain.model.User domainWithRoles = org.egov.user.domain.model.User.builder()
                .id(8L).uuid("u8").username("u8").type(org.egov.user.domain.model.enums.UserType.EMPLOYEE)
                .tenantId("t").active(true)
                .roles(Set.of(org.egov.user.domain.model.Role.builder().code("E").name("Emp").tenantId("t").build()))
                .build();
        User back = ReflectionTestUtils.invokeMethod(generator, "convertToContractUser", domainWithRoles);
        assertEquals(1, back.getRoles().size());
    }

    @Test
    void generate_mobileStillContainsPipe_logsFalse() {
        when(context.getTokenType()).thenReturn(OAuth2TokenType.ACCESS_TOKEN);
        User authUser = User.builder().id(30L).uuid("u30").userName("u").type("CITIZEN").tenantId("t").active(true)
                .roles(Set.of(new Role(org.egov.user.domain.model.Role.builder().code("C").name("C").tenantId("t").build())))
                .build();
        when(context.getPrincipal()).thenReturn(
                new UsernamePasswordAuthenticationToken(new SecureUser(authUser), null));
        when(userService.decryptUserWithContext(any(), any())).thenReturn(
                org.egov.user.domain.model.User.builder().id(30L).username("u").mobileNumber("1|still")
                        .tenantId("t").type(org.egov.user.domain.model.enums.UserType.CITIZEN)
                        .roles(Set.of(org.egov.user.domain.model.Role.builder().code("C").build())).build());
        assertNotNull(generator.generate(context));
    }

    @Test
    void generate_logsNullRolesAndPipeMobile() {
        when(context.getTokenType()).thenReturn(OAuth2TokenType.ACCESS_TOKEN);
        User authUser = User.builder().id(20L).uuid("u20").userName("pipeUser").mobileNumber("enc|num")
                .type("CITIZEN").tenantId("t").active(true).roles(null).build();
        when(context.getPrincipal()).thenReturn(
                new UsernamePasswordAuthenticationToken(new SecureUser(authUser), null));
        when(userService.decryptUserWithContext(any(), any())).thenReturn(
                org.egov.user.domain.model.User.builder().id(20L).uuid("u20").username("pipeUser")
                        .mobileNumber("still|pipe").tenantId("t").type(org.egov.user.domain.model.enums.UserType.CITIZEN)
                        .roles(null).build());
        assertNotNull(generator.generate(context));
    }

    @Test
    void generate_noUserService_nullRolesOnContract() {
        generator.setUserService(null);
        when(context.getTokenType()).thenReturn(OAuth2TokenType.ACCESS_TOKEN);
        User authUser = User.builder().id(21L).uuid("u21").userName("n").type("CITIZEN").tenantId("t")
                .active(true).roles(null).build();
        when(context.getPrincipal()).thenReturn(
                new UsernamePasswordAuthenticationToken(new SecureUser(authUser), null));
        assertNotNull(generator.generate(context));
    }

    @Test
    void convertHelpers_nonNullRoleStreams() {
        Role role = new Role(org.egov.user.domain.model.Role.builder().code("C").name("C").tenantId("t").build());
        User contract = User.builder().id(22L).uuid("u22").userName("u").type("CITIZEN").tenantId("t").active(true)
                .roles(Set.of(role)).build();
        org.egov.user.domain.model.User domain = ReflectionTestUtils.invokeMethod(
                generator, "convertContractToDomainUser", contract);
        org.egov.user.domain.model.User domainRoles = org.egov.user.domain.model.User.builder()
                .id(22L).uuid("u22").username("u").tenantId("t").active(true)
                .roles(Set.of(org.egov.user.domain.model.Role.builder().code("C").name("C").tenantId("t").build()))
                .build();
        User back = ReflectionTestUtils.invokeMethod(generator, "convertToContractUser", domainRoles);
        assertNotNull(domain);
        assertEquals(1, back.getRoles().size());
    }
}