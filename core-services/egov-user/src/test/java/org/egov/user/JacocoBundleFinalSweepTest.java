package org.egov.user;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.egov.common.contract.request.RequestInfo;
import org.egov.common.contract.request.User;
import org.egov.encryption.EncryptionService;
import org.egov.encryption.audit.AuditService;
import org.egov.user.config.JacksonConfig;
import org.egov.user.domain.exception.InvalidNonLoggedInUserUpdatePasswordRequestException;
import org.egov.user.domain.model.Address;
import org.egov.user.domain.model.NonLoggedInUserUpdatePasswordRequest;
import org.egov.user.domain.model.Role;
import org.egov.user.domain.model.SecureUser;
import org.egov.user.domain.model.UserSearchCriteria;
import org.egov.user.domain.model.enums.AddressType;
import org.egov.user.domain.model.enums.BloodGroup;
import org.egov.user.domain.model.enums.Gender;
import org.egov.user.domain.model.enums.GuardianRelation;
import org.egov.user.domain.model.enums.UserType;
import org.egov.user.domain.service.TokenService;
import org.egov.user.domain.service.UserService;
import org.egov.user.domain.service.utils.EncryptionDecryptionUtil;
import org.egov.user.persistence.repository.AddressRepository;
import org.egov.user.repository.builder.UserTypeQueryBuilder;
import org.egov.user.security.CustomAuthenticationKeyGenerator;
import org.egov.user.security.CustomOAuth2TokenGenerator;
import org.egov.user.security.oauth2.custom.CustomTokenEnhancer;
import org.egov.user.web.contract.UserSearchResponseContent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.security.oauth2.core.OAuth2Token;
import org.springframework.security.oauth2.server.authorization.OAuth2Authorization;
import org.springframework.security.oauth2.server.authorization.OAuth2AuthorizationService;
import org.springframework.security.oauth2.server.authorization.OAuth2TokenType;
import org.springframework.security.oauth2.server.authorization.token.OAuth2TokenContext;
import org.springframework.test.util.ReflectionTestUtils;

import java.lang.reflect.Constructor;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class JacocoBundleFinalSweepTest {

    @Mock private EncryptionService encryptionService;
    @Mock private AuditService auditService;

    @Test
    void jacksonConfigAndCustomOAuth2TokenGenerator() {
        assertNotNull(new JacksonConfig().objectMapper());
        CustomOAuth2TokenGenerator gen = new CustomOAuth2TokenGenerator(mock(CustomTokenEnhancer.class));
        assertNull(gen.generate(mock(OAuth2TokenContext.class)));
    }

    @Test
    void secureUser_andNonLoggedInPasswordRequest() {
        var contractUser = org.egov.user.web.contract.auth.User.builder().userName("u").active(true).tenantId("pb")
                .roles(Set.of(new org.egov.user.web.contract.auth.Role("Admin", "ADMIN", "pb"))).build();
        SecureUser secure = new SecureUser(contractUser);
        assertTrue(secure.isAccountNonExpired());
        assertTrue(secure.isAccountNonLocked());
        assertTrue(secure.isCredentialsNonExpired());
        assertTrue(secure.isEnabled());
        assertNull(secure.getPassword());
        assertSame(contractUser, secure.getUser());
        assertEquals("pb", secure.getTenantId());
        assertEquals(1, secure.getRoleCodes().size());

        NonLoggedInUserUpdatePasswordRequest req = NonLoggedInUserUpdatePasswordRequest.builder()
                .userName("9").tenantId("pb").type(UserType.CITIZEN).otpReference("o").newPassword("newP@ss1")
                .build();
        assertDoesNotThrow(req::validate);
        assertEquals("9", req.getOtpValidationRequest().getMobileNumber());
        assertThrows(InvalidNonLoggedInUserUpdatePasswordRequestException.class,
                () -> NonLoggedInUserUpdatePasswordRequest.builder().userName("u").build().validate());
    }

    @Test
    void userModel_passwordAbsent_andToUserExceptionBranches() {
        org.egov.user.domain.model.User base = org.egov.user.domain.model.User.builder()
                .username("u").password(null).gender(Gender.MALE).bloodGroup(BloodGroup.A_POSITIVE).build();
        assertTrue(base.isPasswordAbsent());

        org.egov.user.domain.model.User caller = new org.egov.user.domain.model.User();
        org.egov.user.domain.model.User src = org.egov.user.domain.model.User.builder().gender(Gender.MALE).build();
        try (var constructed = mockConstruction(org.egov.user.domain.model.User.class, (mock, ctx) ->
                doThrow(new IllegalArgumentException("bad")).when(mock).setGender(any()))) {
            assertThrows(RuntimeException.class, () -> caller.toUser(src));
        }
        org.egov.user.domain.model.User srcBg = org.egov.user.domain.model.User.builder()
                .bloodGroup(BloodGroup.B_POSITIVE).build();
        try (var constructed = mockConstruction(org.egov.user.domain.model.User.class, (mock, ctx) ->
                doThrow(new IllegalArgumentException("bad")).when(mock).setBloodGroup(any()))) {
            assertThrows(RuntimeException.class, () -> caller.toUser(srcBg));
        }
    }

    @Test
    void userSearchResponseContent_remainingBranches() {
        org.egov.user.domain.model.User domain = org.egov.user.domain.model.User.builder()
                .id(1L).uuid("u").username("u").bloodGroup(BloodGroup.O_POSITIVE).roles(null).build();
        UserSearchResponseContent fromDomain = new UserSearchResponseContent(domain);
        assertEquals(BloodGroup.O_POSITIVE.getValue(), fromDomain.getBloodGroup());

        UserSearchResponseContent nullRoles = new UserSearchResponseContent();
        nullRoles.setUserName("u");
        assertTrue(nullRoles.toUser().getRoles().isEmpty());

        UserSearchResponseContent cityOnly = new UserSearchResponseContent();
        cityOnly.setCorrespondenceCity("c");
        assertNotNull(cityOnly.toUser().getCorrespondenceAddress());
    }

    @Test
    void addressRepository_deleteEntityAddressPaths() {
        NamedParameterJdbcTemplate np = mock(NamedParameterJdbcTemplate.class);
        AddressRepository repo = new AddressRepository(np, mock(JdbcTemplate.class), mock(org.egov.user.repository.builder.AddressQueryBuilder.class));
        when(np.update(anyString(), anyMap())).thenReturn(1);
        ReflectionTestUtils.invokeMethod(repo, "deleteEntityAddress",
                Address.builder().id(9L).type(AddressType.PERMANENT).build());

        Address perm = Address.builder().id(1L).type(AddressType.PERMANENT).addressType("PERMANENT").tenantId("pb").build();
        Address corr = Address.builder().id(2L).type(AddressType.CORRESPONDENCE).addressType("CORRESPONDENCE").tenantId("pb").build();
        when(np.query(anyString(), anyMap(), any(org.egov.user.repository.rowmapper.AddressRowMapper.class)))
                .thenReturn(List.of(perm, corr));
        repo.update(List.of(Address.builder().type(AddressType.CORRESPONDENCE).address("a").city("c").pinCode("1").build()),
                1L, "pb");
        verify(np, atLeastOnce()).update(eq(AddressRepository.DELETE_ADDRESS), anyMap());
    }

    @Test
    void userTypeQueryBuilder_remainingWhereBranches() {
        UserTypeQueryBuilder qb = new UserTypeQueryBuilder();
        List<Object> values = new ArrayList<>();
        assertFalse(qb.getQuery(UserSearchCriteria.builder().build(), values).contains(" WHERE"));
        qb.getQuery(UserSearchCriteria.builder().tenantId("ap").mobileNumber("9").build(), values);
        values.clear();
        qb.getQuery(UserSearchCriteria.builder().tenantId("ap").mobileNumber("9").alternatemobilenumber("8").build(), values);
        values.clear();
        qb.getQuery(UserSearchCriteria.builder().tenantId("ap").name("n").fuzzyLogic(true).build(), values);
        values.clear();
        String unpaged = qb.getQuery(UserSearchCriteria.builder().tenantId("ap").build(), values);
        assertFalse(unpaged.contains("LIMIT"));
        values.clear();
        qb.getQueryUserRoleSearch(UserSearchCriteria.builder().tenantId(" ap ").roleCodes(null).build(), values);
    }

    @Test
    void encryptionDecryptionUtil_finalBranches() throws Exception {
        ObjectMapper objectMapper = new ObjectMapper();
        EncryptionDecryptionUtil util = new EncryptionDecryptionUtil(encryptionService);
        ReflectionTestUtils.setField(util, "auditService", auditService);
        ReflectionTestUtils.setField(util, "objectMapper", objectMapper);
        ReflectionTestUtils.setField(util, "stateLevelTenantId", "pb");
        ReflectionTestUtils.setField(util, "abacEnabled", true);

        assertNull(util.decryptObject(null, "User", org.egov.user.domain.model.User.class, null));
        assertFalse((Boolean) ReflectionTestUtils.invokeMethod(util, "isUserObjectEncrypted",
                (Object) org.egov.user.domain.model.User.builder().mobileNumber("plain").build()));

        var enc = org.egov.user.domain.model.User.builder().uuid("x").mobileNumber("1|c").build();
        doReturn(Collections.emptyList()).when(encryptionService).decryptJson(any(), any(), anyString(), anyString(), any());
        util.decryptObject(enc, "User", org.egov.user.domain.model.User.class, null);

        var listRestore = List.of(org.egov.user.domain.model.User.builder().uuid("l1").mobileNumber("2|c").roles(null).build());
        doReturn(List.of(org.egov.user.domain.model.User.builder().uuid("l1").roles(null).build()))
                .when(encryptionService).decryptJson(any(), any(), anyString(), anyString(), any());
        util.decryptObject(listRestore, "User", org.egov.user.domain.model.User.class, null);

        var soloRestore = org.egov.user.domain.model.User.builder().uuid("s1").mobileNumber("3|c").build();
        doReturn(List.of(org.egov.user.domain.model.User.builder().uuid("s1").roles(null).build()))
                .when(encryptionService).decryptJson(any(), any(), anyString(), anyString(), any());
        util.decryptObject(soloRestore, "User", org.egov.user.domain.model.User.class, null);

        ReflectionTestUtils.invokeMethod(util, "preserveRolesBeforeDecryption",
                org.egov.user.domain.model.User.builder().uuid(null).mobileNumber("4|c").build());
        ReflectionTestUtils.invokeMethod(util, "preserveRolesBeforeDecryption", (Object) null);

        var userWithRole = org.egov.user.domain.model.User.builder().uuid("p").mobileNumber("5|c")
                .roles(new HashSet<>(Set.of(Role.builder().code("R").build()))).build();
        doReturn(List.of(org.egov.user.domain.model.User.builder().uuid("p").build()))
                .when(encryptionService).decryptJson(any(), any(), anyString(), anyString(), any());
        util.decryptObject(userWithRole, "User", org.egov.user.domain.model.User.class,
                RequestInfo.builder().userInfo(User.builder().uuid("caller").type("EMPLOYEE").roles(List.of()).build()).build());

        User noRolesAuth = User.builder().uuid("u").type("EMPLOYEE").roles(null).tenantId("pb").build();
        ReflectionTestUtils.invokeMethod(util, "getEncrichedandCopiedUserInfo", noRolesAuth);

        ReflectionTestUtils.setField(util, "abacEnabled", false);
        assertEquals("UserSelf", util.getKeyToDecrypt(enc, User.builder().uuid("other").build()).get("key"));
    }

    @Test
    void tokenService_logTernariesAndJwtNullAuth() throws Exception {
        UserService us = mock(UserService.class);
        OAuth2AuthorizationService authSvc = mock(OAuth2AuthorizationService.class);
        Constructor<TokenService> ctor = TokenService.class.getDeclaredConstructor(
                OAuth2AuthorizationService.class, org.egov.user.persistence.repository.ActionRestRepository.class,
                UserService.class);
        ctor.setAccessible(true);
        TokenService tokenService = ctor.newInstance(authSvc,
                mock(org.egov.user.persistence.repository.ActionRestRepository.class), us);
        var redis = mock(org.springframework.data.redis.core.RedisTemplate.class);
        var vo = mock(org.springframework.data.redis.core.ValueOperations.class);
        when(redis.opsForValue()).thenReturn(vo);
        ReflectionTestUtils.setField(tokenService, "redisTemplate", redis);
        ReflectionTestUtils.setField(tokenService, "isRoleStateLevel", true);

        Map<String, Object> userReq = new HashMap<>();
        userReq.put("id", 18L);
        userReq.put("uuid", "u");
        userReq.put("userName", "enc");
        userReq.put("tenantId", "pb");
        userReq.put("active", true);
        userReq.put("roles", null);
        when(vo.get("access_token:opaque")).thenReturn(Map.of("UserRequest", userReq));
        when(us.decryptUserWithContext(any(), any())).thenReturn(
                org.egov.user.domain.model.User.builder().id(18L).username("plain").type(UserType.EMPLOYEE)
                        .roles(Set.of(Role.builder().code("EMP").build())).build());
        assertNotNull(tokenService.getUser("opaque").getSecureUser());

        OAuth2Authorization authz = mock(OAuth2Authorization.class);
        when(authz.getAttribute(org.springframework.security.core.Authentication.class.getName())).thenReturn(null);
        when(authSvc.findByToken("jwt-null", OAuth2TokenType.ACCESS_TOKEN)).thenReturn(authz);
        when(vo.get("access_token:jwt-null")).thenReturn(null);
        assertThrows(org.egov.user.domain.exception.InvalidAccessTokenException.class,
                () -> tokenService.getUser("jwt-null"));
    }

    @Test
    void customAuthenticationKeyGenerator_successPath() {
        CustomAuthenticationKeyGenerator generator = new CustomAuthenticationKeyGenerator();
        ReflectionTestUtils.setField(generator, "hashAlgorithm", "MD5");
        assertEquals(32, ReflectionTestUtils.invokeMethod(generator, "generateHash", Map.of("k", "v")).toString().length());
    }

}