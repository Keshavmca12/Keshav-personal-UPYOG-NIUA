package org.egov.user.domain.service.utils;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.egov.common.contract.request.RequestInfo;
import org.egov.common.contract.request.Role;
import org.egov.common.contract.request.User;
import org.egov.encryption.EncryptionService;
import org.egov.encryption.audit.AuditService;
import org.egov.user.domain.model.Address;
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
class EncryptionDecryptionUtilCompletionTest {

    @Mock private EncryptionService encryptionService;
    @Mock private AuditService auditService;
    private ObjectMapper objectMapper;
    private EncryptionDecryptionUtil util;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        util = new EncryptionDecryptionUtil(encryptionService);
        ReflectionTestUtils.setField(util, "auditService", auditService);
        ReflectionTestUtils.setField(util, "objectMapper", objectMapper);
        ReflectionTestUtils.setField(util, "stateLevelTenantId", "pb");
        ReflectionTestUtils.setField(util, "abacEnabled", true);
    }

    @Test
    void encryptedFormat_numberFormatCatch() {
        assertFalse((Boolean) ReflectionTestUtils.invokeMethod(util, "isEncryptedFormat", "notNumber|c"));
    }

    @Test
    void isUserObjectEncrypted_nullObject() {
        assertFalse((Boolean) ReflectionTestUtils.invokeMethod(util, "isUserObjectEncrypted", (Object) null));
    }

    @Test
    void encryptedField_emptyValueNotTreatedAsEncrypted() {
        var plain = org.egov.user.domain.model.User.builder().mobileNumber("").emailId("   ").build();
        assertFalse((Boolean) ReflectionTestUtils.invokeMethod(util, "isObjectEncrypted", plain));
    }

    @Test
    void preserveRoles_singleUserWithRoles() throws Exception {
        var user = org.egov.user.domain.model.User.builder().uuid("solo").mobileNumber("9|c")
                .roles(new HashSet<>(Set.of(org.egov.user.domain.model.Role.builder().code("R").build()))).build();
        doReturn(List.of(user)).when(encryptionService).decryptJson(any(), any(), anyString(), anyString(), any());
        util.decryptObject(user, "User", org.egov.user.domain.model.User.class, null);
    }

    @Test
    void preserveRoles_unencryptedCopiesNonNullRoles() {
        var u = org.egov.user.domain.model.User.builder().uuid("p").mobileNumber("plain")
                .roles(new HashSet<>(Set.of(org.egov.user.domain.model.Role.builder().code("R").build()))).build();
        util.decryptObject(u, "User", org.egov.user.domain.model.User.class, null);
        assertEquals(1, u.getRoles().size());
    }

    @Test
    void preserveRoles_nullAndNonNullRolesOnUsers() throws Exception {
        var withRoles = org.egov.user.domain.model.User.builder().uuid("a").mobileNumber("1|c")
                .roles(new HashSet<>(Set.of(org.egov.user.domain.model.Role.builder().code("R").build()))).build();
        var nullRoles = org.egov.user.domain.model.User.builder().uuid("b").mobileNumber("2|c").roles(null).build();
        doReturn(List.of(withRoles, nullRoles)).when(encryptionService)
                .decryptJson(any(), any(), anyString(), anyString(), any());
        util.decryptObject(List.of(withRoles, nullRoles), "User", org.egov.user.domain.model.User.class,
                RequestInfo.builder().userInfo(User.builder().uuid("x").type("EMPLOYEE").roles(List.of()).build()).build());

        doReturn(List.of(nullRoles)).when(encryptionService).decryptJson(any(), any(), anyString(), anyString(), any());
        util.decryptObject(nullRoles, "User", org.egov.user.domain.model.User.class, null);
    }

    @Test
    void restoreRoles_listAndSingleWithoutPreserved() {
        var solo = org.egov.user.domain.model.User.builder().uuid("solo").roles(null).build();
        ReflectionTestUtils.invokeMethod(util, "restoreRolesAfterDecryption", solo, Map.of());
        assertNotNull(solo.getRoles());

        var listUser = org.egov.user.domain.model.User.builder().uuid("l").roles(null).build();
        ReflectionTestUtils.invokeMethod(util, "restoreRolesAfterDecryption", List.of(listUser), Map.of());
        assertNotNull(listUser.getRoles());

        var mapped = org.egov.user.domain.model.User.builder().uuid("m").roles(null).build();
        ReflectionTestUtils.invokeMethod(util, "restoreRolesAfterDecryption", mapped,
                Map.of("m", Set.of(org.egov.user.domain.model.Role.builder().code("R").build())));
        assertEquals(1, mapped.getRoles().size());
    }

    @Test
    void isUserDecryptingForSelf_listAndSingleBranches() {
        var u = org.egov.user.domain.model.User.builder().uuid("a").build();
        assertTrue(util.isUserDecryptingForSelf(u, User.builder().uuid("A").build()));
        assertTrue(util.isUserDecryptingForSelf(List.of(u), User.builder().uuid("a").build()));
        assertFalse(util.isUserDecryptingForSelf(List.of(u, u), User.builder().uuid("a").build()));
        assertEquals("SingleSearchResult", util.getKeyToDecrypt(u, User.builder().uuid("b").build()).get("purpose"));
    }

    @Test
    void preserveAndRestore_catchWarnings() {
        org.egov.user.domain.model.User evilPreserve = mock(org.egov.user.domain.model.User.class);
        when(evilPreserve.getUuid()).thenThrow(new RuntimeException("preserve"));
        ReflectionTestUtils.invokeMethod(util, "preserveRolesBeforeDecryption", List.of(evilPreserve));

        org.egov.user.domain.model.User evilRestore = mock(org.egov.user.domain.model.User.class);
        when(evilRestore.getUuid()).thenReturn("u");
        when(evilRestore.getRoles()).thenThrow(new RuntimeException("restore"));
        ReflectionTestUtils.invokeMethod(util, "restoreRolesAfterDecryption", List.of(evilRestore), Map.of());
    }

    @Test
    void decryptRoles_enrichmentAndSelfBranches() throws Exception {
        assertFalse(util.isUserDecryptingForSelf(
                org.egov.user.domain.model.User.builder().uuid(null).build(), User.builder().uuid("a").build()));

        var enc = org.egov.user.domain.model.User.builder().uuid("self").mobileNumber("3|c").build();
        doReturn(List.of(enc)).when(encryptionService).decryptJson(any(), any(), eq("UserSelf"), eq("Self"), any());
        util.decryptObject(enc, null, org.egov.user.domain.model.User.class,
                RequestInfo.builder().userInfo(User.builder().uuid("self").type("CITIZEN").roles(List.of()).build()).build());

        User enriched = User.builder().uuid("op").type("CUSTOM").roles(
                List.of(Role.builder().code("OTHER").name("O").id(1L).build())).build();
        ReflectionTestUtils.invokeMethod(util, "getEncrichedandCopiedUserInfo", enriched);

        ReflectionTestUtils.setField(util, "abacEnabled", false);
        assertEquals("AbacDisabled", util.getKeyToDecrypt(enc, User.builder().build()).get("purpose"));
        ReflectionTestUtils.setField(util, "abacEnabled", true);
        assertEquals("Address", util.getKeyToDecrypt(new Address(), User.builder().build()).get("key"));
    }

    @Test
    void unwrapAfterDecrypt_whenListReturnsEmpty() throws Exception {
        var enc = org.egov.user.domain.model.User.builder().mobileNumber("4|c").uuid("u").build();
        doReturn(Collections.emptyList()).when(encryptionService).decryptJson(any(), any(), anyString(), anyString(), any());
        assertNotNull(util.decryptObject(enc, "User", org.egov.user.domain.model.User.class, null));
    }

    @Test
    void plainList_mixedRolesAndEncryptedRestoreInit() throws Exception {
        var withRoles = org.egov.user.domain.model.User.builder().uuid("a").mobileNumber("plain")
                .roles(new HashSet<>(Set.of(org.egov.user.domain.model.Role.builder().code("R").build()))).build();
        var nullRoles = org.egov.user.domain.model.User.builder().uuid("b").mobileNumber("plain").roles(null).build();
        util.decryptObject(List.of(withRoles, nullRoles), "User", org.egov.user.domain.model.User.class, null);

        var enc = org.egov.user.domain.model.User.builder().uuid("e").mobileNumber("9|c").build();
        doReturn(List.of(org.egov.user.domain.model.User.builder().uuid("dec").roles(null).build()))
                .when(encryptionService).decryptJson(any(), any(), anyString(), anyString(), any());
        util.decryptObject(enc, "User", org.egov.user.domain.model.User.class, null);

        var solo = org.egov.user.domain.model.User.builder().uuid("s").mobileNumber("8|c").build();
        doReturn(List.of(org.egov.user.domain.model.User.builder().uuid("s").roles(null).build()))
                .when(encryptionService).decryptJson(any(), any(), anyString(), anyString(), any());
        util.decryptObject(solo, "User", org.egov.user.domain.model.User.class, null);

        assertTrue((Boolean) ReflectionTestUtils.invokeMethod(util, "isObjectEncrypted",
                org.egov.user.domain.model.User.builder().pan("12|cipher").build()));
        assertFalse((Boolean) ReflectionTestUtils.invokeMethod(util, "isEncryptedFormat", "12|"));
    }

    @Test
    void decrypt_auditFailureAndNullRequestInfo() throws Exception {
        var enc = org.egov.user.domain.model.User.builder().uuid("u").mobileNumber("3|c").build();
        doThrow(new RuntimeException("audit")).when(auditService).audit(any(), anyString(), anyString(), any());
        doReturn(List.of(enc)).when(encryptionService).decryptJson(any(), any(), anyString(), anyString(), any());
        util.decryptObject(enc, null, org.egov.user.domain.model.User.class,
                RequestInfo.builder().userInfo(User.builder().uuid("x").build()).build());
        util.decryptObject(enc, "User", org.egov.user.domain.model.User.class, null);
    }
}