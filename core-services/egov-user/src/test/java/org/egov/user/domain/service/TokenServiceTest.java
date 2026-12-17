package org.egov.user.domain.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.lang.reflect.Constructor;
import java.util.*;

import org.egov.user.domain.exception.InvalidAccessTokenException;
import org.egov.user.domain.model.Action;
import org.egov.user.domain.model.SecureUser;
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
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.server.authorization.OAuth2Authorization;
import org.springframework.security.oauth2.server.authorization.OAuth2AuthorizationService;
import org.springframework.security.oauth2.server.authorization.OAuth2TokenType;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class TokenServiceTest {

    @Mock private OAuth2AuthorizationService authorizationService;
    @Mock private ActionRestRepository actionRestRepository;
    @Mock private UserService userService;
    @Mock private RedisTemplate<String, Object> redisTemplate;
    @Mock private ValueOperations<String, Object> valueOperations;
    private TokenService tokenService;

    @BeforeEach
    void setUp() throws Exception {
        Constructor<TokenService> c = TokenService.class.getDeclaredConstructor(
                OAuth2AuthorizationService.class, ActionRestRepository.class, UserService.class);
        c.setAccessible(true);
        tokenService = c.newInstance(authorizationService, actionRestRepository, userService);
        ReflectionTestUtils.setField(tokenService, "redisTemplate", redisTemplate);
        ReflectionTestUtils.setField(tokenService, "isRoleStateLevel", false);
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
    }

    @Test void blankToken() { assertThrows(InvalidAccessTokenException.class, () -> tokenService.getUser("")); }

    @Test void jwtPath() {
        String token = "jwt";
        SecureUser su = new SecureUser(sampleUser());
        Authentication auth = new UsernamePasswordAuthenticationToken(su, null);
        OAuth2Authorization authorization = mock(OAuth2Authorization.class);
        when(authorization.getAttribute(Authentication.class.getName())).thenReturn(auth);
        when(authorizationService.findByToken(token, OAuth2TokenType.ACCESS_TOKEN)).thenReturn(authorization);
        assertSame(su, tokenService.getUser(token).getSecureUser());
    }

    @Test void opaqueMissing() {
        when(authorizationService.findByToken("op", OAuth2TokenType.ACCESS_TOKEN)).thenReturn(null);
        when(valueOperations.get("access_token:op")).thenReturn(null);
        assertThrows(InvalidAccessTokenException.class, () -> tokenService.getUser("op"));
    }

    @Test void opaqueNoUserRequest() {
        when(authorizationService.findByToken("op", OAuth2TokenType.ACCESS_TOKEN)).thenReturn(null);
        when(valueOperations.get("access_token:op")).thenReturn(Map.of("x", 1));
        assertThrows(InvalidAccessTokenException.class, () -> tokenService.getUser("op"));
    }

    @Test void opaqueWithActions() {
        ReflectionTestUtils.setField(tokenService, "isRoleStateLevel", true);
        when(authorizationService.findByToken("op", OAuth2TokenType.ACCESS_TOKEN)).thenReturn(null);
        when(valueOperations.get("access_token:op")).thenReturn(Map.of("UserRequest", opaqueUser()));
        when(userService.decryptUserWithContext(any(), any())).thenReturn(
                org.egov.user.domain.model.User.builder().id(18L).tenantId("pb.amritsar").active(true).username("u").build());
        List<Action> actions = List.of(Action.builder().name("A").url("/a").build());
        when(actionRestRepository.getActionByRoleCodes(any(), eq("pb"), any())).thenReturn(actions);
        assertEquals(actions, tokenService.getUser("op").getActions());
    }

    @Test void opaqueDecryptFail() {
        when(authorizationService.findByToken("op", OAuth2TokenType.ACCESS_TOKEN)).thenReturn(null);
        when(valueOperations.get("access_token:op")).thenReturn(Map.of("UserRequest", opaqueUser()));
        when(userService.decryptUserWithContext(any(), any())).thenThrow(new RuntimeException());
        assertEquals(18L, tokenService.getUser("op").getSecureUser().getUser().getId());
    }

    @Test void extractRoles() {
        Map<String, Object> req = new HashMap<>(opaqueUser());
        req.put("roles", List.of(Map.of("name", "E", "code", "EMP", "tenantId", "pb"), new Role("C", "CIT", "pb"), 1));
        @SuppressWarnings("unchecked")
        HashSet<Role> roles = ReflectionTestUtils.invokeMethod(tokenService, "extractRolesFromUserRequest", req);
        assertEquals(2, roles.size());
    }

    @Test void extractRoles_nullAndNonCollection() {
        @SuppressWarnings("unchecked")
        HashSet<Role> emptyRoles = ReflectionTestUtils.invokeMethod(tokenService, "extractRolesFromUserRequest",
                Map.of("id", 1));
        assertTrue(emptyRoles.isEmpty());
        Map<String, Object> badType = new HashMap<>();
        badType.put("roles", "not-a-collection");
        @SuppressWarnings("unchecked")
        HashSet<Role> stillEmpty = ReflectionTestUtils.invokeMethod(tokenService, "extractRolesFromUserRequest", badType);
        assertTrue(stillEmpty.isEmpty());
    }

    @Test void extractRoles_mapThrows() {
        Map<String, Object> brokenRole = new HashMap<>();
        Object badRole = mock(Object.class, withSettings().defaultAnswer(invocation -> { throw new RuntimeException("bad"); }));
        brokenRole.put("roles", List.of(badRole));
        @SuppressWarnings("unchecked")
        HashSet<Role> roles = ReflectionTestUtils.invokeMethod(tokenService, "extractRolesFromUserRequest", brokenRole);
        assertTrue(roles.isEmpty());
        @SuppressWarnings("unchecked")
        Map<String, Object> evilMap = mock(Map.class);
        when(evilMap.get(anyString())).thenThrow(new RuntimeException("map get"));
        brokenRole.put("roles", List.of(evilMap));
        @SuppressWarnings("unchecked")
        HashSet<Role> fromEvilMap = ReflectionTestUtils.invokeMethod(tokenService, "extractRolesFromUserRequest", brokenRole);
        assertTrue(fromEvilMap.isEmpty());
    }

    @Test void extractRoles_collectionThrows() {
        Map<String, Object> brokenRole = new HashMap<>();
        @SuppressWarnings("unchecked")
        Collection<Object> evil = mock(Collection.class);
        when(evil.stream()).thenThrow(new RuntimeException("stream"));
        brokenRole.put("roles", evil);
        @SuppressWarnings("unchecked")
        HashSet<Role> roles = ReflectionTestUtils.invokeMethod(tokenService, "extractRolesFromUserRequest", brokenRole);
        assertTrue(roles.isEmpty());
    }

    @Test void jwtOpaqueTenantNotStateLevel() {
        String token = "jwt";
        SecureUser su = new SecureUser(sampleUser());
        Authentication auth = new UsernamePasswordAuthenticationToken(su, null);
        OAuth2Authorization authorization = mock(OAuth2Authorization.class);
        when(authorization.getAttribute(Authentication.class.getName())).thenReturn(auth);
        when(authorizationService.findByToken(token, OAuth2TokenType.ACCESS_TOKEN)).thenReturn(authorization);
        assertNull(tokenService.getUser(token).getActions());
        ReflectionTestUtils.setField(tokenService, "isRoleStateLevel", false);
        when(authorizationService.findByToken("op", OAuth2TokenType.ACCESS_TOKEN)).thenReturn(null);
        when(valueOperations.get("access_token:op")).thenReturn(Map.of("UserRequest", opaqueUser()));
        when(actionRestRepository.getActionByRoleCodes(any(), eq("pb.amritsar"), any())).thenReturn(List.of());
        assertNotNull(tokenService.getUser("op").getActions());
    }

    @Test void convertNulls() {
        assertNull(ReflectionTestUtils.invokeMethod(tokenService, "convertContractToDomainUser", new Object[]{null}));
        assertNull(ReflectionTestUtils.invokeMethod(tokenService, "convertToContractUser", new Object[]{null}));
    }

    @Test void jwtPrincipalNotSecureUser_fallsThroughToOpaque() {
        String token = "jwt";
        Authentication authentication = mock(Authentication.class);
        when(authentication.getPrincipal()).thenReturn("not-secure");
        OAuth2Authorization authorization = mock(OAuth2Authorization.class);
        when(authorization.getAttribute(Authentication.class.getName())).thenReturn(authentication);
        when(authorizationService.findByToken(token, OAuth2TokenType.ACCESS_TOKEN)).thenReturn(authorization);
        when(valueOperations.get("access_token:jwt")).thenReturn(null);
        assertThrows(InvalidAccessTokenException.class, () -> tokenService.getUser(token));
    }

    @Test void opaqueUserIdIntegerBranch() {
        when(authorizationService.findByToken("op", OAuth2TokenType.ACCESS_TOKEN)).thenReturn(null);
        Map<String, Object> userReq = opaqueUser();
        userReq.put("id", Integer.valueOf(18));
        when(valueOperations.get("access_token:op")).thenReturn(Map.of("UserRequest", userReq));
        when(userService.decryptUserWithContext(any(), any())).thenReturn(
                org.egov.user.domain.model.User.builder().id(18L).username("u").roles(Set.of()).build());
        assertEquals(18L, tokenService.getUser("op").getSecureUser().getUser().getId());
    }

    @Test void getUser_returnsOpaqueDetailWithoutSecureUser() {
        TokenService spy = spy(tokenService);
        doReturn(new UserDetail(null, null)).when(spy).getUserFromOpaqueToken("opaque-null");
        assertNull(spy.getUser("opaque-null").getSecureUser());
    }

    private static User sampleUser() {
        return User.builder().id(18L).userName("u").name("u").type(UserType.EMPLOYEE.name()).active(true)
                .tenantId("pb.amritsar").roles(Set.of(new Role("E", "EMP", "pb"))).build();
    }

    private static Map<String, Object> opaqueUser() {
        Map<String, Object> m = new HashMap<>();
        m.put("id", 18); m.put("uuid", "u"); m.put("userName", "enc"); m.put("name", "n"); m.put("mobileNumber", "9");
        m.put("emailId", "e"); m.put("locale", "en"); m.put("type", "EMPLOYEE"); m.put("tenantId", "pb.amritsar");
        m.put("active", true); m.put("roles", List.of(Map.of("name", "E", "code", "EMP", "tenantId", "pb")));
        return m;
    }

    @Test
    void opaqueDecryptSuccess_nullRolesAndLongUserId() {
        when(authorizationService.findByToken("op", OAuth2TokenType.ACCESS_TOKEN)).thenReturn(null);
        Map<String, Object> userReq = opaqueUser();
        userReq.put("id", 18L);
        userReq.put("roles", null);
        when(valueOperations.get("access_token:op")).thenReturn(Map.of("UserRequest", userReq));
        org.egov.user.domain.model.User decrypted = org.egov.user.domain.model.User.builder().id(18L).username("plain")
                .roles(Set.of(org.egov.user.domain.model.Role.builder().code("EMP").build())).type(UserType.EMPLOYEE).build();
        when(userService.decryptUserWithContext(any(), any())).thenReturn(decrypted);
        UserDetail detail = tokenService.getUser("op");
        assertNotNull(detail.getSecureUser().getUser().getRoles());
    }

    @Test
    void convertHelpers_nullTypeAndRoles() {
        org.egov.user.web.contract.auth.User contract = User.builder().id(1L).uuid("u").userName("n")
                .type(null).roles(null).build();
        org.egov.user.domain.model.User domain = ReflectionTestUtils.invokeMethod(tokenService, "convertContractToDomainUser", contract);
        assertNotNull(domain.getRoles());
        assertTrue(domain.getRoles().isEmpty());
        org.egov.user.domain.model.User back = org.egov.user.domain.model.User.builder().id(1L).uuid("u")
                .username("n").type(null).roles(null).active(true).build();
        User contractBack = ReflectionTestUtils.invokeMethod(tokenService, "convertToContractUser", back);
        assertNotNull(contractBack.getRoles());
    }

    @Test
    void extractRoles_unexpectedItemType() {
        Map<String, Object> req = new HashMap<>();
        req.put("roles", List.of(42));
        @SuppressWarnings("unchecked")
        HashSet<Role> roles = ReflectionTestUtils.invokeMethod(tokenService, "extractRolesFromUserRequest", req);
        assertTrue(roles.isEmpty());
    }

}