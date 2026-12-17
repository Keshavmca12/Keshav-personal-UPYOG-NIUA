package org.egov.user.domain.service;

import org.egov.user.domain.model.UserDetail;
import org.egov.user.domain.model.enums.UserType;
import org.egov.user.persistence.repository.ActionRestRepository;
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
import org.springframework.security.oauth2.server.authorization.OAuth2AuthorizationService;
import org.springframework.test.util.ReflectionTestUtils;

import java.lang.reflect.Constructor;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class TokenServiceBranchCompletionTest {

    @Mock private OAuth2AuthorizationService authorizationService;
    @Mock private ActionRestRepository actionRestRepository;
    @Mock private UserService userService;
    @Mock private RedisTemplate<String, Object> redisTemplate;
    @Mock private ValueOperations<String, Object> valueOperations;
    private TokenService tokenService;

    @BeforeEach
    void setUp() throws Exception {
        Constructor<TokenService> ctor = TokenService.class.getDeclaredConstructor(
                OAuth2AuthorizationService.class, ActionRestRepository.class, UserService.class);
        ctor.setAccessible(true);
        tokenService = ctor.newInstance(authorizationService, actionRestRepository, userService);
        ReflectionTestUtils.setField(tokenService, "redisTemplate", redisTemplate);
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
    }

    @Test
    void opaquePath_logsAndConvertsAllBranches() throws Exception {
        Map<String, Object> userReq = new HashMap<>();
        userReq.put("id", 18L);
        userReq.put("uuid", "u");
        userReq.put("userName", "enc");
        userReq.put("tenantId", "pb.amritsar");
        userReq.put("active", true);
        userReq.put("roles", List.of(Map.of("name", "E", "code", "EMP", "tenantId", "pb")));
        when(valueOperations.get("access_token:full")).thenReturn(Map.of("UserRequest", userReq));
        when(userService.decryptUserWithContext(any(), any())).thenReturn(
                org.egov.user.domain.model.User.builder().id(18L).username("plain").type(UserType.EMPLOYEE)
                        .roles(Set.of(org.egov.user.domain.model.Role.builder().code("EMP").name("E").tenantId("pb").build()))
                        .active(true).build());
        ReflectionTestUtils.setField(tokenService, "isRoleStateLevel", true);
        when(actionRestRepository.getActionByRoleCodes(any(), eq("pb"), any())).thenReturn(List.of());
        assertNotNull(tokenService.getUserFromOpaqueToken("full"));
        assertNotNull(tokenService.getUser("full").getActions());

        User contract = User.builder().id(1L).uuid("u").userName("n").type(UserType.EMPLOYEE.name())
                .roles(Set.of(new Role("E", "EMP", "pb"))).active(true).build();
        org.egov.user.domain.model.User domain = ReflectionTestUtils.invokeMethod(
                tokenService, "convertContractToDomainUser", contract);
        assertNotNull(domain.getRoles());
        User back = ReflectionTestUtils.invokeMethod(tokenService, "convertToContractUser",
                org.egov.user.domain.model.User.builder().id(1L).uuid("u").username("n").type(UserType.EMPLOYEE)
                        .roles(Set.of(org.egov.user.domain.model.Role.builder().code("EMP").build())).active(true).build());
        assertNotNull(back.getRoles());
    }

    @Test
    void opaqueToken_cityLevelTenantAndLongId() {
        Map<String, Object> userReq = new HashMap<>();
        userReq.put("id", 18L);
        userReq.put("uuid", "u");
        userReq.put("userName", "enc");
        userReq.put("tenantId", "pb");
        userReq.put("active", true);
        userReq.put("roles", List.of(new org.egov.user.web.contract.auth.Role("E", "EMP", "pb")));
        when(valueOperations.get("access_token:city")).thenReturn(Map.of("UserRequest", userReq));
        when(userService.decryptUserWithContext(any(), any())).thenReturn(
                org.egov.user.domain.model.User.builder().id(18L).username("plain").type(UserType.EMPLOYEE)
                        .tenantId("pb.amritsar").roles(Set.of(org.egov.user.domain.model.Role.builder().code("EMP").build()))
                        .active(true).build());
        ReflectionTestUtils.setField(tokenService, "isRoleStateLevel", true);
        when(actionRestRepository.getActionByRoleCodes(any(), eq("pb"), any())).thenReturn(List.of());
        assertNotNull(tokenService.getUser("city").getActions());

        userReq.put("id", 19L);
        when(valueOperations.get("access_token:roleset")).thenReturn(Map.of("UserRequest", userReq));
        when(userService.decryptUserWithContext(any(), any())).thenReturn(
                org.egov.user.domain.model.User.builder().id(19L).username("x").type(UserType.EMPLOYEE)
                        .roles(Set.of()).active(true).build());
        assertNotNull(tokenService.getUser("roleset"));
    }

    @Test
    void extractRoles_directRoleObjectAndMapFailure() throws Exception {
        Map<String, Object> userReq = new HashMap<>();
        userReq.put("id", 1);
        userReq.put("uuid", "u");
        userReq.put("userName", "u");
        userReq.put("tenantId", "pb");
        userReq.put("active", Boolean.TRUE);
        userReq.put("roles", List.of(new org.egov.user.web.contract.auth.Role("N", "C", "pb"), "bad"));
        when(valueOperations.get("access_token:mix")).thenReturn(Map.of("UserRequest", userReq));
        when(userService.decryptUserWithContext(any(), any())).thenReturn(
                org.egov.user.domain.model.User.builder().id(1L).username("u").active(true).build());
        assertNotNull(tokenService.getUserFromOpaqueToken("mix"));
    }

    @Test
    void opaque_decryptFailureAndNonCollectionRoles() {
        Map<String, Object> userReq = new HashMap<>();
        userReq.put("id", 5L);
        userReq.put("uuid", "u");
        userReq.put("userName", "n");
        userReq.put("tenantId", "pb");
        userReq.put("active", Boolean.TRUE);
        userReq.put("roles", "bad-type");
        when(valueOperations.get("access_token:fail")).thenReturn(Map.of("UserRequest", userReq));
        when(userService.decryptUserWithContext(any(), any()))
                .thenThrow(new RuntimeException("decrypt"))
                .thenReturn(org.egov.user.domain.model.User.builder().id(6L).username("n").active(true).roles(null).build());
        assertNotNull(tokenService.getUserFromOpaqueToken("fail"));

        Map<String, Object> nullRoleReq = new HashMap<>(userReq);
        nullRoleReq.put("roles", null);
        nullRoleReq.put("id", 6L);
        when(valueOperations.get("access_token:nullroles")).thenReturn(Map.of("UserRequest", nullRoleReq));
        assertNotNull(tokenService.getUser("nullroles"));
    }

    @Test
    void opaque_logsNullRoleCountsAndJwtPath() {
        Map<String, Object> userReq = new HashMap<>();
        userReq.put("id", 7L);
        userReq.put("uuid", "u");
        userReq.put("userName", "n");
        userReq.put("tenantId", "pb");
        userReq.put("active", Boolean.TRUE);
        userReq.put("roles", null);
        when(valueOperations.get("access_token:logs")).thenReturn(Map.of("UserRequest", userReq));
        when(userService.decryptUserWithContext(any(), any())).thenReturn(
                org.egov.user.domain.model.User.builder().id(7L).username("n").active(true).roles(null).build());
        assertNotNull(tokenService.getUserFromOpaqueToken("logs"));

        ReflectionTestUtils.setField(tokenService, "isRoleStateLevel", false);
        when(valueOperations.get("access_token:local")).thenReturn(Map.of("UserRequest", userReq));
        when(userService.decryptUserWithContext(any(), any())).thenReturn(
                org.egov.user.domain.model.User.builder().id(7L).username("n").active(true).tenantId("pb").build());
        assertNotNull(tokenService.getUser("local"));
    }

    @Test
    void jwtTokenPath_returnsSecureUser() throws Exception {
        org.springframework.security.oauth2.server.authorization.OAuth2Authorization authz =
                mock(org.springframework.security.oauth2.server.authorization.OAuth2Authorization.class);
        org.egov.user.domain.model.SecureUser secure = new org.egov.user.domain.model.SecureUser(
                org.egov.user.web.contract.auth.User.builder().userName("jwt").active(true).tenantId("pb").build());
        org.springframework.security.authentication.UsernamePasswordAuthenticationToken auth =
                new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(secure, null);
        when(authz.getAttribute(org.springframework.security.core.Authentication.class.getName())).thenReturn(auth);
        when(authorizationService.findByToken("jwt-tok", org.springframework.security.oauth2.server.authorization.OAuth2TokenType.ACCESS_TOKEN))
                .thenReturn(authz);
        assertNotNull(tokenService.getUser("jwt-tok"));
    }

    @Test
    void convertUsers_nullRoleCollections() throws Exception {
        User nullRolesContract = User.builder().id(1L).uuid("u").userName("n").active(true).roles(null).build();
        org.egov.user.domain.model.User domain = ReflectionTestUtils.invokeMethod(
                tokenService, "convertContractToDomainUser", nullRolesContract);
        assertTrue(domain.getRoles().isEmpty());
        org.egov.user.domain.model.User domainNull = org.egov.user.domain.model.User.builder()
                .id(1L).username("n").active(true).roles(null).build();
        User back = ReflectionTestUtils.invokeMethod(tokenService, "convertToContractUser", domainNull);
        assertTrue(back.getRoles().isEmpty());
    }

    @Test
    void getUser_stateLevelTenantWithoutDot() {
        Map<String, Object> userReq = new HashMap<>();
        userReq.put("id", 30L);
        userReq.put("uuid", "u");
        userReq.put("userName", "n");
        userReq.put("tenantId", "pb");
        userReq.put("active", true);
        when(valueOperations.get("access_token:state")).thenReturn(Map.of("UserRequest", userReq));
        when(userService.decryptUserWithContext(any(), any())).thenReturn(
                org.egov.user.domain.model.User.builder().id(30L).username("n").tenantId("pb").active(true).build());
        ReflectionTestUtils.setField(tokenService, "isRoleStateLevel", true);
        when(actionRestRepository.getActionByRoleCodes(any(), eq("pb"), any())).thenReturn(List.of());
        assertNotNull(tokenService.getUser("state").getActions());
    }

    @Test
    void opaque_nullUserDetailBranch() {
        when(valueOperations.get("access_token:missing")).thenReturn(null);
        assertThrows(org.egov.user.domain.exception.InvalidAccessTokenException.class,
                () -> tokenService.getUserFromOpaqueToken("missing"));
    }

    @Test
    void getUser_opaqueDetailWithoutSecureUserReturnsEarly() {
        TokenService spy = spy(tokenService);
        doReturn(new UserDetail(null, null)).when(spy).getUserFromOpaqueToken("bare");
        assertNull(spy.getUser("bare").getSecureUser());
    }

    @Test
    void getUser_nullOpaqueUserDetailReturnsNull() {
        TokenService spy = spy(tokenService);
        doReturn(null).when(spy).getUserFromOpaqueToken("null-detail");
        assertNull(spy.getUser("null-detail"));
    }
}