package org.egov.user;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.egov.common.contract.request.RequestInfo;
import org.egov.common.contract.request.Role;
import org.egov.common.contract.request.User;
import org.egov.encryption.EncryptionService;
import org.egov.encryption.audit.AuditService;
import org.egov.user.domain.model.SecureUser;
import org.egov.user.domain.model.UpdateRequest;
import org.egov.user.domain.model.enums.BloodGroup;
import org.egov.user.domain.model.enums.Gender;
import org.egov.user.domain.model.enums.UserType;
import org.egov.user.domain.service.EnhancedRedisOAuth2AuthorizationService;
import org.egov.user.domain.service.RedisOAuth2AuthorizationService;
import org.egov.user.domain.service.utils.EncryptionDecryptionUtil;
import org.egov.user.domain.service.utils.UserConstants;
import org.egov.user.persistence.repository.AuditRepository;
import org.egov.user.security.CustomAuthenticationKeyGenerator;
import org.egov.user.web.contract.UserSearchResponseContent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.SetOperations;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.security.oauth2.server.authorization.OAuth2Authorization;
import org.springframework.security.oauth2.server.authorization.OAuth2AuthorizationService;
import org.springframework.security.oauth2.server.authorization.OAuth2TokenType;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class JacocoRemainingGapsTest {

    @Mock private EncryptionService encryptionService;
    @Mock private AuditService auditService;

    @Test
    void userConstantsAndSecureUserNullRoles() {
        assertEquals("Address", UserConstants.USER_ADDRESS_ENCRYPTION_KEY);
        SecureUser secure = new SecureUser(org.egov.user.web.contract.auth.User.builder()
                .userName("u").active(false).tenantId("pb").roles(null).build());
        assertFalse(secure.isAccountNonLocked());
        assertTrue(secure.getRoleCodes().isEmpty());
    }

    @Test
    void updateRequest_validAndInvalidBloodGroup() {
        UpdateRequest valid = new UpdateRequest(org.egov.user.domain.model.User.builder().username("u").build());
        ReflectionTestUtils.setField(valid, "bloodGroup", "A_POSITIVE");
        assertNotNull(valid.toDomain(1L, false).getBloodGroup());

        UpdateRequest fromValue = new UpdateRequest(org.egov.user.domain.model.User.builder().username("u").build());
        ReflectionTestUtils.setField(fromValue, "bloodGroup", "O+");
        assertEquals(BloodGroup.O_POSITIVE, fromValue.toDomain(1L, false).getBloodGroup());
    }

    @Test
    void userToUser_validBloodGroupPath() {
        org.egov.user.domain.model.User caller = new org.egov.user.domain.model.User();
        org.egov.user.domain.model.User src = org.egov.user.domain.model.User.builder()
                .bloodGroup(BloodGroup.AB_POSITIVE).gender(Gender.MALE).active(true).build();
        assertEquals(BloodGroup.AB_POSITIVE, caller.toUser(src).getBloodGroup());
    }

    @Test
    void encryptionUtil_plainObjectRolePreserveAndMismatchUuid() throws Exception {
        EncryptionDecryptionUtil util = util();
        var withRoles = org.egov.user.domain.model.User.builder().uuid("a").mobileNumber("plain")
                .roles(Set.of(org.egov.user.domain.model.Role.builder().code("R").build())).build();
        util.decryptObject(withRoles, "User", org.egov.user.domain.model.User.class, null);

        var nullRoles = org.egov.user.domain.model.User.builder().uuid("b").mobileNumber("plain").roles(null).build();
        util.decryptObject(List.of(nullRoles), "User", org.egov.user.domain.model.User.class, null);

        assertFalse((Boolean) ReflectionTestUtils.invokeMethod(util, "isEncryptedFormat", "1|"));

        var enc = org.egov.user.domain.model.User.builder().uuid("a").mobileNumber("2|c").build();
        doReturn(List.of(org.egov.user.domain.model.User.builder().uuid("other").roles(null).build()))
                .when(encryptionService).decryptJson(any(), any(), anyString(), anyString(), any());
        util.decryptObject(enc, "User", org.egov.user.domain.model.User.class, null);

        org.egov.common.contract.request.User caller = org.egov.common.contract.request.User.builder().uuid("op").type("EMPLOYEE")
                .roles(List.of(Role.builder().code("EMPLOYEE").name("E").id(1L).tenantId("pb").build())).build();
        ReflectionTestUtils.invokeMethod(util, "getEncrichedandCopiedUserInfo", caller);
    }

    @Test
    void auditRepository_validEnumsAndHttpPhoto() {
        var n = mock(org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate.class);
        var j = mock(org.springframework.jdbc.core.JdbcTemplate.class);
        AuditRepository repo = new AuditRepository(n, j);
        org.egov.user.domain.model.User user = org.egov.user.domain.model.User.builder().id(1L).uuid("u").username("u").tenantId("pb")
                .password("p").photo("https://cdn/x.jpg").mobileNumber("9")
                .bloodGroup(BloodGroup.A_POSITIVE)
                .guardianRelation(org.egov.user.domain.model.enums.GuardianRelation.FATHER)
                .type(UserType.CITIZEN).gender(Gender.MALE).build();
        repo.auditUser(user, 1L, "auditor");
        verify(n).update(eq(AuditRepository.INSERT_AUDIT_DETAILS), anyMap());
    }

    @Test
    void customAuthKeyGenerator_scopeAndTenantBranches() {
        CustomAuthenticationKeyGenerator gen = new CustomAuthenticationKeyGenerator();
        ReflectionTestUtils.setField(gen, "hashAlgorithm", "MD5");

        OAuth2Authorization noScopes = mock(OAuth2Authorization.class);
        when(noScopes.getRegisteredClientId()).thenReturn("c");
        when(noScopes.getPrincipalName()).thenReturn("u");
        when(noScopes.getAuthorizedScopes()).thenReturn(null);
        when(noScopes.getAttributes()).thenReturn(Map.of("tenantId", ""));
        assertEquals(32, gen.extractKey(noScopes).length());

        OAuth2Authorization withTenant = mock(OAuth2Authorization.class);
        when(withTenant.getRegisteredClientId()).thenReturn("c");
        when(withTenant.getPrincipalName()).thenReturn(null);
        when(withTenant.getAuthorizedScopes()).thenReturn(Set.of());
        when(withTenant.getAttributes()).thenReturn(Map.of("tenantId", "pb"));
        assertEquals(32, gen.extractKey(withTenant).length());

        assertEquals(32, gen.extractKeyFromAuthentication(
                new org.springframework.security.authentication.UsernamePasswordAuthenticationToken("u", "p"),
                "c", null).length());
    }

    @Test
    void redisOAuthServices_nullIndexesAndMisses() {
        RedisTemplate<String, Object> redis = mock(RedisTemplate.class);
        ValueOperations<String, Object> vo = mock(ValueOperations.class);
        SetOperations<String, Object> so = mock(SetOperations.class);
        when(redis.opsForValue()).thenReturn(vo);
        when(redis.opsForSet()).thenReturn(so);

        EnhancedRedisOAuth2AuthorizationService enhanced = new EnhancedRedisOAuth2AuthorizationService(redis);
        OAuth2Authorization auth = mock(OAuth2Authorization.class);
        when(auth.getId()).thenReturn("id");
        when(auth.getPrincipalName()).thenReturn("p");
        when(auth.getAccessToken()).thenReturn(null);
        when(auth.getRefreshToken()).thenReturn(null);
        enhanced.save(auth);
        enhanced.remove(auth);
        when(vo.get(anyString())).thenReturn(null);
        assertNull(enhanced.findByToken("missing", OAuth2TokenType.ACCESS_TOKEN));
        when(so.members(anyString())).thenReturn(null);
        assertTrue(enhanced.findByPrincipalName("p").isEmpty());
        when(so.members(anyString())).thenReturn(Set.of("ghost"));
        when(vo.get("oauth2:authorization:ghost")).thenReturn(null);
        assertTrue(enhanced.findByPrincipalName("p").isEmpty());

        RedisOAuth2AuthorizationService basic = new RedisOAuth2AuthorizationService(redis);
        basic.save(auth);
        basic.remove(auth);
        assertNull(basic.findByToken("x", OAuth2TokenType.ACCESS_TOKEN));
    }

    @Test
    void userSearchResponseContent_equalsBranches() {
        UserSearchResponseContent a = new UserSearchResponseContent();
        a.setUserName("u");
        a.setUuid("1");
        UserSearchResponseContent b = new UserSearchResponseContent();
        b.setUserName("u");
        b.setUuid("2");
        assertNotEquals(a, b);
        assertEquals(a, a);
    }

    private EncryptionDecryptionUtil util() {
        EncryptionDecryptionUtil util = new EncryptionDecryptionUtil(encryptionService);
        ReflectionTestUtils.setField(util, "auditService", auditService);
        ReflectionTestUtils.setField(util, "objectMapper", new ObjectMapper());
        ReflectionTestUtils.setField(util, "stateLevelTenantId", "pb");
        ReflectionTestUtils.setField(util, "abacEnabled", true);
        return util;
    }

}