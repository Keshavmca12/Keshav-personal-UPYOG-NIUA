package org.egov.user.domain.service.utils;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.egov.common.contract.request.RequestInfo;
import org.egov.common.contract.request.Role;
import org.egov.common.contract.request.User;
import org.egov.encryption.EncryptionService;
import org.egov.encryption.audit.AuditService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EncryptionDecryptionUtilBundle100Test {

    @Mock private EncryptionService encryptionService;
    @Mock private AuditService auditService;
    private EncryptionDecryptionUtil util;

    @BeforeEach
    void setUp() {
        util = new EncryptionDecryptionUtil(encryptionService);
        ReflectionTestUtils.setField(util, "auditService", auditService);
        ReflectionTestUtils.setField(util, "objectMapper", new ObjectMapper());
        ReflectionTestUtils.setField(util, "stateLevelTenantId", "pb");
        ReflectionTestUtils.setField(util, "abacEnabled", true);
    }

    @Test
    void preserveRoles_nonNullRolesOnListAndSingle() {
        var role = org.egov.user.domain.model.Role.builder().code("R").build();
        var listUser = org.egov.user.domain.model.User.builder().uuid("a").roles(new HashSet<>(Set.of(role))).build();
        var soloUser = org.egov.user.domain.model.User.builder().uuid("b").roles(new HashSet<>(Set.of(role))).build();
        Map<?, ?> mapList = ReflectionTestUtils.invokeMethod(util, "preserveRolesBeforeDecryption", List.of(listUser));
        assertTrue(mapList.containsKey("a"));
        Map<?, ?> mapSolo = ReflectionTestUtils.invokeMethod(util, "preserveRolesBeforeDecryption", soloUser);
        assertTrue(mapSolo.containsKey("b"));
    }

    @Test
    void restoreRoles_initEmptyWhenNotPreserved() {
        var listUser = org.egov.user.domain.model.User.builder().uuid("x").roles(null).build();
        var soloUser = org.egov.user.domain.model.User.builder().uuid("y").roles(null).build();
        ReflectionTestUtils.invokeMethod(util, "restoreRolesAfterDecryption", List.of(listUser), Map.of());
        assertNotNull(listUser.getRoles());
        ReflectionTestUtils.invokeMethod(util, "restoreRolesAfterDecryption", soloUser, Map.of());
        assertNotNull(soloUser.getRoles());
    }

    @Test
    void decrypt_plainListPreservesNonNullRoleCopy() {
        var role = org.egov.user.domain.model.Role.builder().code("R").build();
        var u = org.egov.user.domain.model.User.builder().uuid("p").mobileNumber("plain")
                .roles(new HashSet<>(Set.of(role))).build();
        util.decryptObject(List.of(u), "User", org.egov.user.domain.model.User.class, null);
        assertEquals(1, u.getRoles().size());
    }

    @Test
    void decrypt_encryptedRestoreInitAndUnwrap() throws Exception {
        var enc = org.egov.user.domain.model.User.builder().uuid("e").mobileNumber("9|c").build();
        var dec = org.egov.user.domain.model.User.builder().uuid("other").roles(null).build();
        doReturn(List.of(dec)).when(encryptionService).decryptJson(any(), any(), anyString(), anyString(), any());
        util.decryptObject(enc, "User", org.egov.user.domain.model.User.class, null);
        assertNotNull(dec.getRoles());

        var enc2 = org.egov.user.domain.model.User.builder().uuid("e2").mobileNumber("8|c").build();
        doReturn(List.of(org.egov.user.domain.model.User.builder().uuid("e2").mobileNumber("plain").build()))
                .when(encryptionService).decryptJson(any(), any(), anyString(), anyString(), any());
        var out = util.decryptObject(enc2, "User", org.egov.user.domain.model.User.class,
                RequestInfo.builder().userInfo(User.builder().uuid("caller").type("EMPLOYEE").roles(List.of()).build()).build());
        assertNotNull(out);

        doReturn(Collections.emptyList()).when(encryptionService).decryptJson(any(), any(), anyString(), anyString(), any());
        util.decryptObject(org.egov.user.domain.model.User.builder().mobileNumber("7|c").build(),
                "User", org.egov.user.domain.model.User.class, null);
    }

    @Test
    void decrypt_nullRequestInfoAndAbacDisabledPurpose() throws Exception {
        ReflectionTestUtils.setField(util, "abacEnabled", false);
        var enc = org.egov.user.domain.model.User.builder().mobileNumber("6|c").uuid("u").build();
        doReturn(List.of(enc)).when(encryptionService).decryptJson(any(), any(), anyString(), eq("AbacDisabled"), any());
        util.decryptObject(enc, null, org.egov.user.domain.model.User.class, null);

        ReflectionTestUtils.setField(util, "abacEnabled", true);
        doReturn(List.of(enc)).when(encryptionService).decryptJson(any(), any(), anyString(), anyString(), any());
        util.decryptObject(enc, null, org.egov.user.domain.model.User.class,
                RequestInfo.builder().apiId("api").userInfo(null).build());
    }

    @Test
    void formatAndObjectEncryptionBranches() {
        assertFalse((Boolean) ReflectionTestUtils.invokeMethod(util, "isEncryptedFormat", "bad|c"));
        assertFalse((Boolean) ReflectionTestUtils.invokeMethod(util, "isEncryptedFormat", "notint|cipher"));
        assertTrue((Boolean) ReflectionTestUtils.invokeMethod(util, "isObjectEncrypted",
                List.of(org.egov.user.domain.model.User.builder().mobileNumber("5|cipher").build())));
        assertFalse((Boolean) ReflectionTestUtils.invokeMethod(util, "isObjectEncrypted", List.of()));
        assertFalse((Boolean) ReflectionTestUtils.invokeMethod(util, "isUserObjectEncrypted",
                org.egov.user.domain.model.User.builder().pan("   ").build()));

        User enrichedNoMatch = User.builder().uuid("u").type("CUSTOM")
                .roles(List.of(Role.builder().code("OTHER").name("O").id(1L).build())).build();
        ReflectionTestUtils.invokeMethod(util, "getEncrichedandCopiedUserInfo", enrichedNoMatch);
        User enrichedMatch = User.builder().uuid("u").type("EMPLOYEE")
                .roles(List.of(Role.builder().code("EMPLOYEE").name("E").id(1L).build())).build();
        ReflectionTestUtils.invokeMethod(util, "getEncrichedandCopiedUserInfo", enrichedMatch);
    }

    @Test
    void encryptObject_wrapsCall() throws Exception {
        var node = new com.fasterxml.jackson.databind.ObjectMapper().createObjectNode().put("k", "v");
        doReturn(node).when(encryptionService).encryptJson(any(), eq("User"), eq("pb"));
        assertEquals("v", util.encryptObject(Map.of("k", "v"), "User", Map.class).get("k"));
    }

    @Test
    void preserveAndRestore_nullRoleSets() {
        var listUser = org.egov.user.domain.model.User.builder().uuid("u1").roles(null).build();
        ReflectionTestUtils.invokeMethod(util, "preserveRolesBeforeDecryption", List.of(listUser));
        var solo = org.egov.user.domain.model.User.builder().uuid("u2").roles(null).build();
        ReflectionTestUtils.invokeMethod(util, "preserveRolesBeforeDecryption", solo);
        var restoreList = org.egov.user.domain.model.User.builder().uuid("u3").roles(null).build();
        ReflectionTestUtils.invokeMethod(util, "restoreRolesAfterDecryption", List.of(restoreList), Map.of());
        var restoreSolo = org.egov.user.domain.model.User.builder().uuid("u4").roles(null).build();
        ReflectionTestUtils.invokeMethod(util, "restoreRolesAfterDecryption", restoreSolo, Map.of());
        assertNotNull(restoreList.getRoles());
        assertNotNull(restoreSolo.getRoles());
    }

    @Test
    void branchSweep_encryptedFieldLoopAndAbac() throws Exception {
        assertTrue((Boolean) ReflectionTestUtils.invokeMethod(util, "isEncryptedFormat", "2|secret"));
        assertTrue((Boolean) ReflectionTestUtils.invokeMethod(util, "isUserObjectEncrypted",
                org.egov.user.domain.model.User.builder().pan("3|enc").build()));
        User withTypeRole = User.builder().uuid("u").type("EMPLOYEE")
                .roles(List.of(Role.builder().code("EMPLOYEE").name("E").id(1L).build())).build();
        ReflectionTestUtils.invokeMethod(util, "getEncrichedandCopiedUserInfo", withTypeRole);
        var encList = List.of(org.egov.user.domain.model.User.builder().uuid("x").mobileNumber("4|c").build());
        doReturn(encList).when(encryptionService).decryptJson(any(), any(), eq("User"), any(), any());
        util.decryptObject(encList, "User", org.egov.user.domain.model.User.class,
                RequestInfo.builder().userInfo(User.builder().uuid("self").type("CITIZEN").roles(List.of()).build()).build());
    }

    @Test
    void decrypt_withNullKeyFromMap() throws Exception {
        var enc = org.egov.user.domain.model.User.builder().mobileNumber("5|c").uuid("self").build();
        doReturn(List.of(enc)).when(encryptionService).decryptJson(any(), any(), eq("UserSelf"), eq("Self"), any());
        util.decryptObject(enc, null, org.egov.user.domain.model.User.class,
                RequestInfo.builder().userInfo(User.builder().uuid("self").type("CITIZEN").roles(List.of()).build()).build());
    }
}