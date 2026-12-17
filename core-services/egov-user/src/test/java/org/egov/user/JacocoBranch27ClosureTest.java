package org.egov.user;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.egov.common.contract.request.RequestInfo;
import org.egov.common.contract.request.Role;
import org.egov.common.contract.request.User;
import org.egov.encryption.EncryptionService;
import org.egov.user.domain.model.Address;
import org.egov.user.domain.model.UserSearchCriteria;
import org.egov.user.domain.model.enums.AddressType;
import org.egov.user.domain.service.utils.EncryptionDecryptionUtil;
import org.egov.user.persistence.repository.AddressRepository;
import org.egov.user.persistence.repository.AuditRepository;
import org.egov.user.repository.builder.UserTypeQueryBuilder;
import org.egov.user.security.CustomAuthenticationKeyGenerator;
import org.egov.user.security.oauth2.custom.CustomOpaqueTokenGenerator;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.server.authorization.OAuth2TokenType;
import org.springframework.security.oauth2.server.authorization.token.OAuth2TokenContext;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/** Closes the last JaCoCo bundle branch gaps. */
class JacocoBranch27ClosureTest {

    @Test
    void user_permanentAddressPresentButEmpty() {
        org.egov.user.domain.model.User u = org.egov.user.domain.model.User.builder()
                .permanentAddress(Address.builder().build()).build();
        assertTrue(u.getPermanentAndCorrespondenceAddresses().isEmpty());
        u = org.egov.user.domain.model.User.builder()
                .permanentAddress(Address.builder().address("a").city("c").pinCode("1").build()).build();
        assertEquals(1, u.getPermanentAndCorrespondenceAddresses().size());
    }

    @Test
    void customAuthKeyGenerator_authenticationWithNullName() {
        CustomAuthenticationKeyGenerator gen = new CustomAuthenticationKeyGenerator();
        ReflectionTestUtils.setField(gen, "hashAlgorithm", "MD5");
        Authentication auth = mock(Authentication.class);
        when(auth.getName()).thenReturn(null);
        assertEquals(32, gen.extractKeyFromAuthentication(auth, "client", Set.of("read")).length());
    }

    @Test
    void encryptionUtil_remainingBranchEdges() throws Exception {
        EncryptionService enc = mock(EncryptionService.class);
        EncryptionDecryptionUtil util = new EncryptionDecryptionUtil(enc);
        ObjectMapper mapper = new ObjectMapper();
        mapper.setSerializationInclusion(JsonInclude.Include.ALWAYS);
        ReflectionTestUtils.setField(util, "objectMapper", mapper);
        ReflectionTestUtils.setField(util, "stateLevelTenantId", "pb");
        ReflectionTestUtils.setField(util, "abacEnabled", true);

        assertFalse((Boolean) ReflectionTestUtils.invokeMethod(util, "isEncryptedFormat", "0|"));
        assertFalse((Boolean) ReflectionTestUtils.invokeMethod(util, "isEncryptedFormat", "-1|x"));
        assertFalse((Boolean) ReflectionTestUtils.invokeMethod(util, "isEncryptedFormat", "notint|x"));
        assertTrue((Boolean) ReflectionTestUtils.invokeMethod(util, "isEncryptedFormat", "0|cipher"));

        assertTrue((Boolean) ReflectionTestUtils.invokeMethod(util, "isUserObjectEncrypted",
                org.egov.user.domain.model.User.builder().mobileNumber("plain").aadhaarNumber("1|secret").build()));

        assertTrue(util.isUserDecryptingForSelf(
                org.egov.user.domain.model.User.builder().uuid("same").build(),
                User.builder().uuid("SAME").build()));
        assertFalse(util.isUserDecryptingForSelf(
                org.egov.user.domain.model.User.builder().uuid("same").build(), null));

        User matchingRole = User.builder().uuid("op").type("CITIZEN")
                .roles(List.of(Role.builder().code("CITIZEN").name("C").id(1L).build())).build();
        User enriched = (User) ReflectionTestUtils.invokeMethod(util, "getEncrichedandCopiedUserInfo", matchingRole);
        assertFalse(enriched.getRoles().isEmpty());
        User nullCodeRole = User.builder().uuid("op2").type("CITIZEN")
                .roles(List.of(Role.builder().code(null).name("X").id(2L).build())).build();
        User enriched2 = (User) ReflectionTestUtils.invokeMethod(util, "getEncrichedandCopiedUserInfo", nullCodeRole);
        assertFalse(enriched2.getRoles().isEmpty());

        assertFalse((Boolean) ReflectionTestUtils.invokeMethod(util, "isUserObjectEncrypted",
                org.egov.user.domain.model.User.builder().name("plain").emailId("also-plain").build()));
        assertTrue((Boolean) ReflectionTestUtils.invokeMethod(util, "isEncryptedFormat", "1|payload"));
        assertTrue((Boolean) ReflectionTestUtils.invokeMethod(util, "isEncryptedFormat", "2|payload"));
        assertFalse((Boolean) ReflectionTestUtils.invokeMethod(util, "isUserObjectEncrypted",
                org.egov.user.domain.model.User.builder().mobileNumber("plain-only").build()));
        assertFalse((Boolean) ReflectionTestUtils.invokeMethod(util, "isUserObjectEncrypted",
                org.egov.user.domain.model.User.builder().mobileNumber("").emailId("").build()));
        assertTrue((Boolean) ReflectionTestUtils.invokeMethod(util, "isUserObjectEncrypted",
                org.egov.user.domain.model.User.builder().mobileNumber(null).emailId("3|cipher").build()));
        assertFalse(util.isUserDecryptingForSelf(
                org.egov.user.domain.model.User.builder().uuid("a").build(),
                User.builder().uuid("b").build()));
        List<Object> listWithNullUser = new ArrayList<>();
        listWithNullUser.add(null);
        assertFalse(util.isUserDecryptingForSelf(listWithNullUser, User.builder().uuid("a").build()));

        ReflectionTestUtils.invokeMethod(util, "preserveRolesBeforeDecryption",
                List.of(org.egov.user.domain.model.User.builder().uuid(null).build(),
                        org.egov.user.domain.model.User.builder().uuid("p").roles(Set.of()).build()));

        var solo = org.egov.user.domain.model.User.builder().uuid("solo").mobileNumber("9|c").build();
        doReturn(Collections.emptyList()).when(enc).decryptJson(any(), any(), anyString(), anyString(), any());
        util.decryptObject(solo, "User", org.egov.user.domain.model.User.class, RequestInfo.builder().build());

        org.egov.user.domain.model.User listItem =
                org.egov.user.domain.model.User.builder().uuid("z").mobileNumber("1|c").build();
        doReturn(List.of(org.egov.user.domain.model.User.builder().uuid("z").build()))
                .when(enc).decryptJson(any(), any(), anyString(), anyString(), any());
        util.decryptObject(List.of(listItem), "User", org.egov.user.domain.model.User.class, null);

        org.egov.user.domain.model.User noPreserve =
                org.egov.user.domain.model.User.builder().uuid("np").mobileNumber("2|c").build();
        doReturn(org.egov.user.domain.model.User.builder().uuid("np").build())
                .when(enc).decryptJson(any(), any(), anyString(), anyString(), any());
        util.decryptObject(noPreserve, "User", org.egov.user.domain.model.User.class, null);

        org.egov.user.domain.model.User noUuidPreserved =
                org.egov.user.domain.model.User.builder().uuid(null).mobileNumber("5|c").build();
        doReturn(List.of(org.egov.user.domain.model.User.builder().uuid("filled").build()))
                .when(enc).decryptJson(any(), any(), anyString(), anyString(), any());
        util.decryptObject(List.of(noUuidPreserved), "User", org.egov.user.domain.model.User.class, null);

        org.egov.user.domain.model.User soloNoPreserve =
                org.egov.user.domain.model.User.builder().uuid(null).mobileNumber("6|c").build();
        doReturn(org.egov.user.domain.model.User.builder().uuid("solo-out").build())
                .when(enc).decryptJson(any(), any(), anyString(), anyString(), any());
        util.decryptObject(soloNoPreserve, "User", org.egov.user.domain.model.User.class, null);

        ReflectionTestUtils.invokeMethod(util, "restoreRolesAfterDecryption",
                org.egov.user.domain.model.User.builder().uuid("solo").build(), Map.of());
        ReflectionTestUtils.invokeMethod(util, "restoreRolesAfterDecryption",
                List.of(org.egov.user.domain.model.User.builder().uuid("lst").build()), Map.of());
        ReflectionTestUtils.invokeMethod(util, "restoreRolesAfterDecryption",
                List.of(org.egov.user.domain.model.User.builder().uuid(null).build()), Map.of());
        ReflectionTestUtils.invokeMethod(util, "restoreRolesAfterDecryption",
                List.of(Address.builder().city("c").build()), Map.of());
        ReflectionTestUtils.invokeMethod(util, "restoreRolesAfterDecryption", "other", Map.of());
        ReflectionTestUtils.invokeMethod(util, "restoreRolesAfterDecryption",
                org.egov.user.domain.model.User.builder().uuid("hit").build(),
                Map.of("hit", Set.of(org.egov.user.domain.model.Role.builder().code("R").build())));
        ReflectionTestUtils.invokeMethod(util, "restoreRolesAfterDecryption",
                org.egov.user.domain.model.User.builder().uuid(null).build(), Map.of());
        assertFalse(util.isUserDecryptingForSelf(
                org.egov.user.domain.model.User.builder().uuid("u").build(),
                User.builder().uuid(null).build()));
    }

    @Test
    void userTypeQueryBuilder_singleCriterionTriggersWhere() {
        UserTypeQueryBuilder qb = new UserTypeQueryBuilder();
        List<Object> values = new ArrayList<>();
        assertTrue(qb.getQuery(UserSearchCriteria.builder().emailId("e@test.com").build(), values).contains("WHERE"));
        values.clear();
        assertTrue(qb.getQuery(UserSearchCriteria.builder().name("Person").build(), values).contains("WHERE"));
    }

    @Test
    void addressAuditAndOpaqueGeneratorBranches() {
        NamedParameterJdbcTemplate np = mock(NamedParameterJdbcTemplate.class);
        AddressRepository addrRepo = new AddressRepository(np, mock(JdbcTemplate.class),
                mock(org.egov.user.repository.builder.AddressQueryBuilder.class));
        when(np.update(anyString(), anyMap()))
                .thenReturn(1)
                .thenThrow(new DataIntegrityViolationException("FK eg_user_address_user_fkey"))
                .thenReturn(1);
        ReflectionTestUtils.invokeMethod(addrRepo, "deleteEntityAddresses",
                List.of(Address.builder().id(3L).build()));
        verify(np).update(eq(AddressRepository.DELETE_ADDRESSES), anyMap());
        Address a = Address.builder().type(AddressType.OTHER).address("l").city("c").pinCode("1").build();
        assertThrows(IllegalArgumentException.class, () -> addrRepo.createAddressV2(a, 2L, "pb"));
        ReflectionTestUtils.invokeMethod(addrRepo, "syncAddressV2IfChanged", null, Map.of(), 1L, "pb");

        AuditRepository audit = new AuditRepository(np, mock(JdbcTemplate.class));
        assertEquals("", ReflectionTestUtils.invokeMethod(AuditRepository.class, "photoForAudit", (String) null));
        assertEquals("https://x", ReflectionTestUtils.invokeMethod(AuditRepository.class, "photoForAudit", "https://x"));
        audit.auditUser(org.egov.user.domain.model.User.builder().id(1L).uuid("u").username("u").tenantId("pb")
                .password("p").photo("local-file").mobileNumber("9").build(), 1L, "op");

        RedisTemplate<String, Object> redis = mock(RedisTemplate.class);
        ValueOperations<String, Object> vo = mock(ValueOperations.class);
        CustomOpaqueTokenGenerator gen = new CustomOpaqueTokenGenerator();
        gen.setRedisTemplate(redis);
        when(redis.opsForValue()).thenReturn(vo);
        OAuth2TokenContext ctx = mock(OAuth2TokenContext.class);
        when(ctx.getTokenType()).thenReturn(OAuth2TokenType.ACCESS_TOKEN);
        when(ctx.getPrincipal()).thenReturn(new UsernamePasswordAuthenticationToken("not-secure-user", "p"));
        assertNotNull(gen.generate(ctx));
    }
}