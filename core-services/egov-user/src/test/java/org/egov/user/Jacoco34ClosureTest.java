package org.egov.user;

import org.egov.common.contract.request.RequestInfo;
import org.egov.encryption.EncryptionService;
import org.egov.user.domain.model.*;
import org.egov.user.domain.model.enums.AddressType;
import org.egov.user.domain.model.enums.UserType;
import org.egov.user.domain.service.TokenService;
import org.egov.user.domain.service.UserService;
import org.egov.user.domain.service.utils.EncryptionDecryptionUtil;
import org.egov.user.persistence.repository.*;
import org.egov.user.repository.builder.UserTypeQueryBuilder;
import org.egov.user.repository.rowmapper.UserResultSetExtractor;
import org.egov.user.repository.rowmapper.UserResultSetExtractorV2;
import org.egov.user.security.CustomAuthenticationKeyGenerator;
import org.egov.user.security.oauth2.custom.CustomOpaqueTokenGenerator;
import org.egov.user.web.contract.UserSearchResponseContent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.oauth2.server.authorization.OAuth2TokenType;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/** One-shot tests for remaining single-branch JaCoCo gaps. */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class Jacoco34ClosureTest {

    @Test
    void user_addressListBranches() {
        assertFalse(User.builder().permanentAddress(null).build().isPermanentAddressInvalid());
        User corrPin = User.builder()
                .correspondenceAddress(Address.builder().pinCode("1").build()).build();
        assertEquals(1, corrPin.getPermanentAndCorrespondenceAddresses().size());
    }

    @Test
    void userSearchResponseContent_cityOnlyMappings() {
        UserSearchResponseContent perm = new UserSearchResponseContent();
        perm.setPermanentCity("c");
        assertNotNull(perm.toUser().getPermanentAddress());
        UserSearchResponseContent corr = new UserSearchResponseContent();
        corr.setCorrespondencePinCode("1");
        assertNotNull(corr.toUser().getCorrespondenceAddress());
    }

    @Test
    void userTypeQueryBuilder_whereClausePartialCriteria() {
        var qb = new UserTypeQueryBuilder();
        List<Object> vals = new ArrayList<>();
        assertFalse(qb.getQuery(UserSearchCriteria.builder().build(), vals).contains("WHERE"));
        vals.clear();
        assertTrue(qb.getQuery(UserSearchCriteria.builder().uuid(List.of("u")).build(), vals).contains("WHERE"));
    }

    @Test
    void customAuthKeyGenerator_nullAuthenticationName() {
        var gen = new CustomAuthenticationKeyGenerator();
        ReflectionTestUtils.setField(gen, "hashAlgorithm", "MD5");
        assertEquals(32, gen.extractKeyFromAuthentication(
                new UsernamePasswordAuthenticationToken(null, "p"), "client", Set.of("read")).length());
        assertEquals(32, gen.extractKeyFromAuthentication(null, "client", Set.of("read")).length());
    }

    @Test
    void encryptionUtil_remainingPrivateBranches() throws Exception {
        EncryptionService enc = mock(EncryptionService.class);
        var util = new EncryptionDecryptionUtil(enc);
        ReflectionTestUtils.setField(util, "objectMapper", new com.fasterxml.jackson.databind.ObjectMapper());
        ReflectionTestUtils.setField(util, "stateLevelTenantId", "pb");
        ReflectionTestUtils.setField(util, "abacEnabled", true);
        assertFalse((Boolean) ReflectionTestUtils.invokeMethod(util, "isEncryptedFormat", "nope"));
        assertFalse((Boolean) ReflectionTestUtils.invokeMethod(util, "isUserObjectEncrypted",
                User.builder().mobileNumber("plain").build()));
        var encUser = User.builder().uuid("u").mobileNumber("1|c").build();
        doReturn(List.of(User.builder().uuid("u").build())).when(enc).decryptJson(any(), any(), anyString(), anyString(), any());
        util.decryptObject(encUser, "User", User.class, RequestInfo.builder().build());
        assertFalse(util.isUserDecryptingForSelf(User.builder().uuid("a").build(),
                org.egov.common.contract.request.User.builder().uuid("b").build()));
        assertTrue((Boolean) ReflectionTestUtils.invokeMethod(util, "isDecryptionForIndividualUser",
                List.of(User.builder().build())));
        ReflectionTestUtils.invokeMethod(util, "preserveRolesBeforeDecryption",
                User.builder().uuid(null).mobileNumber("1|c").build());
        var listDec = List.of(User.builder().uuid("l").mobileNumber("2|c").build());
        doReturn(List.of(User.builder().uuid("l").build())).when(enc).decryptJson(any(), any(), anyString(), anyString(), any());
        util.decryptObject(listDec, "User", User.class, null);
        var soloDec = User.builder().uuid("s").mobileNumber("3|c").build();
        doReturn(List.of(User.builder().uuid("s").build())).when(enc).decryptJson(any(), any(), anyString(), anyString(), any());
        util.decryptObject(soloDec, "User", User.class, null);
    }

    @Test
    void addressRepository_deleteAndCreateBranches() {
        NamedParameterJdbcTemplate np = mock(NamedParameterJdbcTemplate.class);
        JdbcTemplate jt = mock(JdbcTemplate.class);
        org.egov.user.repository.builder.AddressQueryBuilder qb =
                mock(org.egov.user.repository.builder.AddressQueryBuilder.class);
        AddressRepository repo = new AddressRepository(np, jt, qb);
        ReflectionTestUtils.invokeMethod(repo, "deleteEntityAddresses",
                List.of(Address.builder().id(2L).type(AddressType.PERMANENT).build()));
        when(np.update(anyString(), anyMap())).thenThrow(
                new DataIntegrityViolationException("eg_user_address_user_fkey violated"));
        Address a = Address.builder().type(AddressType.OTHER).address("a").city("c").pinCode("1").build();
        assertThrows(IllegalArgumentException.class, () -> repo.createAddressV2(a, 9L, "pb"));
        repo.updateExistingAddressesV2(List.of(), 1L, "pb");
        ReflectionTestUtils.invokeMethod(repo, "syncAddressV2IfChanged",
                Address.builder().type(null).build(), Map.of(), 1L, "pb");
    }

    @Test
    void otpAndAuditBranches() {
        var rest = mock(org.springframework.web.client.RestTemplate.class);
        OtpRepository otpRepo = new OtpRepository("h", "s", "v", rest);
        when(rest.postForObject(contains("v"), any(), eq(org.egov.user.persistence.dto.OtpResponse.class)))
                .thenReturn(new org.egov.user.persistence.dto.OtpResponse(null, null));
        assertFalse(otpRepo.validateOtp(org.egov.user.web.contract.OtpValidateRequest.builder().build()));
        var n = mock(NamedParameterJdbcTemplate.class);
        AuditRepository audit = new AuditRepository(n, mock(JdbcTemplate.class));
        audit.auditUser(User.builder().id(1L).uuid("u").username("u").tenantId("pb").password("p")
                .photo("https://x").mobileNumber("9").build(), 1L, "auditor");
    }

    @Test
    void tokenService_stateLevelTenantFalse() throws Exception {
        var ctor = TokenService.class.getDeclaredConstructor(
                org.springframework.security.oauth2.server.authorization.OAuth2AuthorizationService.class,
                org.egov.user.persistence.repository.ActionRestRepository.class, UserService.class);
        ctor.setAccessible(true);
        UserService us = mock(UserService.class);
        TokenService ts = ctor.newInstance(
                mock(org.springframework.security.oauth2.server.authorization.OAuth2AuthorizationService.class),
                mock(org.egov.user.persistence.repository.ActionRestRepository.class), us);
        var redis = mock(org.springframework.data.redis.core.RedisTemplate.class);
        var vo = mock(org.springframework.data.redis.core.ValueOperations.class);
        when(redis.opsForValue()).thenReturn(vo);
        ReflectionTestUtils.setField(ts, "redisTemplate", redis);
        ReflectionTestUtils.setField(ts, "isRoleStateLevel", false);
        Map<String, Object> userReq = new HashMap<>();
        userReq.put("id", 1L);
        userReq.put("uuid", "u");
        userReq.put("userName", "u");
        userReq.put("tenantId", "pb.city");
        userReq.put("active", true);
        when(vo.get("access_token:t")).thenReturn(Map.of("UserRequest", userReq));
        when(us.decryptUserWithContext(any(), any())).thenReturn(
                User.builder().id(1L).username("u").tenantId("pb.city").type(UserType.EMPLOYEE)
                        .roles(Set.of(Role.builder().code("E").build())).build());
        when(vo.get("access_token:missing")).thenReturn(null);
        assertThrows(org.egov.user.domain.exception.InvalidAccessTokenException.class, () -> ts.getUser("missing"));
        assertNotNull(ts.getUser("t"));
    }

    @Test
    void opaqueGenerator_storesRolesList() throws Exception {
        org.springframework.data.redis.core.RedisTemplate<String, Object> redis = mock(org.springframework.data.redis.core.RedisTemplate.class);
        org.springframework.data.redis.core.ValueOperations<String, Object> vo =
                mock(org.springframework.data.redis.core.ValueOperations.class);
        UserService userService = mock(UserService.class);
        CustomOpaqueTokenGenerator gen = new CustomOpaqueTokenGenerator();
        gen.setRedisTemplate(redis);
        gen.setUserService(userService);
        when(redis.opsForValue()).thenReturn(vo);
        var ctx = mock(org.springframework.security.oauth2.server.authorization.token.OAuth2TokenContext.class);
        when(ctx.getTokenType()).thenReturn(OAuth2TokenType.ACCESS_TOKEN);
        var authRole = new org.egov.user.web.contract.auth.Role("N", "CODE", "pb");
        var authUser = org.egov.user.web.contract.auth.User.builder().id(1L).uuid("u").userName("u")
                .type("EMPLOYEE").tenantId("pb").active(true).roles(Set.of(authRole)).build();
        when(ctx.getPrincipal()).thenReturn(new UsernamePasswordAuthenticationToken(
                new org.egov.user.domain.model.SecureUser(authUser), null));
        when(userService.decryptUserWithContext(any(), any())).thenReturn(
                User.builder().id(1L).uuid("u").username("u").tenantId("pb").type(UserType.EMPLOYEE)
                        .roles(Set.of(Role.builder().code("CODE").name("N").tenantId("pb").build())).build());
        assertNotNull(gen.generate(ctx));
    }

    @Test
    void userService_digilockerValidateBranch() {
        String pwdRegex = "((?=.*\\d)(?=.*[a-z])(?=.*[A-Z])(?=.*[@#$%])(?=\\S+$))";
        UserService us = new UserService(mock(UserRepository.class), mock(OtpRepository.class),
                mock(FileStoreRepository.class), mock(org.springframework.security.crypto.password.PasswordEncoder.class),
                mock(EncryptionDecryptionUtil.class), 90, false, false, pwdRegex, 15, 8,
                mock(AddressRepository.class));
        ReflectionTestUtils.setField(us, "isCitizenLoginOtpBased", false);
        User digi = User.builder().username("900").type(UserType.CITIZEN).digilockerRegistration(true).build();
        ReflectionTestUtils.invokeMethod(us, "validateAndEnrichCitizen", digi);
        assertEquals("900", digi.getMobileNumber());
    }
}