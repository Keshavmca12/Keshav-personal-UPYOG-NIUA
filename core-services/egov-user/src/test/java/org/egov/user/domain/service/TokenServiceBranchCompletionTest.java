package org.egov.user.domain.service;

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
}