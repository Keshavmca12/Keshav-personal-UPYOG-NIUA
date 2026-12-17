package org.egov.user.domain.service.utils;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.egov.common.contract.request.RequestInfo;
import org.egov.common.contract.request.Role;
import org.egov.common.contract.request.User;
import org.egov.encryption.EncryptionService;
import org.egov.encryption.audit.AuditService;
import org.egov.tracer.model.CustomException;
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
class EncryptionDecryptionUtilTest {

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

    @Test void encryptNull() { assertNull(util.encryptObject(null, "User", Map.class)); }

    @Test void encryptSuccess() throws Exception {
        var encrypted = objectMapper.createObjectNode().put("name", "enc");
        doReturn(encrypted).when(encryptionService).encryptJson(any(), eq("User"), eq("pb"));
        var result = util.encryptObject(Map.of("name", "n"), "User", Map.class);
        assertEquals("enc", result.get("name"));
    }

    @Test void encryptFailure() throws Exception {
        doThrow(new RuntimeException("x")).when(encryptionService).encryptJson(any(), anyString(), anyString());
        assertEquals("ENCRYPTION_ERROR", assertThrows(CustomException.class,
                () -> util.encryptObject("x", "User", String.class)).getCode());
    }

    @Test void decryptPlainUser() {
        var user = org.egov.user.domain.model.User.builder().uuid("u").mobileNumber("plain").build();
        assertSame(user, util.decryptObject(user, "User", org.egov.user.domain.model.User.class, null));
    }

    @Test void decryptEncryptedUser() throws Exception {
        var enc = org.egov.user.domain.model.User.builder().uuid("u").mobileNumber("1|c").roles(
                new HashSet<>(List.of(org.egov.user.domain.model.Role.builder().code("ADMIN").build()))).build();
        var dec = org.egov.user.domain.model.User.builder().uuid("u").mobileNumber("plain").build();
        doReturn(List.of(dec)).when(encryptionService).decryptJson(any(), any(), anyString(), anyString(), any());
        org.egov.user.domain.model.User out = util.decryptObject(enc, "User", org.egov.user.domain.model.User.class,
                RequestInfo.builder().userInfo(User.builder().uuid("o").type("EMPLOYEE").roles(new ArrayList<>()).build()).build());
        assertEquals("plain", out.getMobileNumber());
        assertEquals(1, out.getRoles().size());
    }

    @Test void decryptFailure() throws Exception {
        var enc = org.egov.user.domain.model.User.builder().mobileNumber("2|c").build();
        doThrow(new RuntimeException()).when(encryptionService).decryptJson(any(), any(), anyString(), anyString(), any());
        assertEquals("DECRYPTION_ERROR", assertThrows(CustomException.class,
                () -> util.decryptObject(enc, "User", org.egov.user.domain.model.User.class, null)).getCode());
    }

    @Test void selfAndKeyHelpers() {
        var du = org.egov.user.domain.model.User.builder().uuid("same").build();
        assertTrue(util.isUserDecryptingForSelf(du, User.builder().uuid("same").build()));
        assertFalse(util.isUserDecryptingForSelf(List.of(), User.builder().build()));
        assertFalse(util.isUserDecryptingForSelf(new Address(), User.builder().build()));
        ReflectionTestUtils.setField(util, "abacEnabled", false);
        assertEquals("AbacDisabled", util.getKeyToDecrypt(du, User.builder().build()).get("purpose"));
        ReflectionTestUtils.setField(util, "abacEnabled", true);
        assertEquals("Address", util.getKeyToDecrypt(new Address(), User.builder().build()).get("key"));
        assertEquals("BulkSearchResult", util.getKeyToDecrypt(List.of(), User.builder().build()).get("purpose"));
    }

    @Test void decryptEncryptedListAndRestoreRoles() throws Exception {
        var enc = org.egov.user.domain.model.User.builder().uuid("u1").mobileNumber("3|c").build();
        var list = List.of(enc);
        var dec = org.egov.user.domain.model.User.builder().uuid("u1").mobileNumber("p").roles(null).build();
        doReturn(List.of(dec)).when(encryptionService).decryptJson(any(), any(), anyString(), anyString(), any());
        List<?> out = util.decryptObject(list, "User", org.egov.user.domain.model.User.class, null);
        assertEquals(1, out.size());
        assertNotNull(((org.egov.user.domain.model.User) out.get(0)).getRoles());
    }

    @Test void decryptUsesAbacDisabledPurposeWhenFlagOff() throws Exception {
        ReflectionTestUtils.setField(util, "abacEnabled", false);
        var enc = org.egov.user.domain.model.User.builder().mobileNumber("4|c").build();
        doReturn(List.of(enc)).when(encryptionService).decryptJson(any(), any(), anyString(), eq("AbacDisabled"), any());
        assertNotNull(util.decryptObject(enc, null, org.egov.user.domain.model.User.class, null));
    }

    @Test void auditFailureDoesNotAbortDecrypt() throws Exception {
        var enc = org.egov.user.domain.model.User.builder().mobileNumber("5|c").build();
        doThrow(new RuntimeException("audit")).when(auditService).audit(any(), anyString(), anyString(), any());
        doReturn(List.of(enc)).when(encryptionService).decryptJson(any(), any(), anyString(), anyString(), any());
        RequestInfo ri = RequestInfo.builder().userInfo(User.builder().uuid("x").type("EMPLOYEE").roles(List.of()).build()).build();
        assertNotNull(util.decryptObject(enc, "User", org.egov.user.domain.model.User.class, ri));
    }

    @Test void moreDecryptAndKeyBranches() throws Exception {
        var enc = org.egov.user.domain.model.User.builder().uuid("self").mobileNumber("1|c").build();
        RequestInfo selfRi = RequestInfo.builder().userInfo(User.builder().uuid("self").type("CITIZEN").roles(List.of()).build()).build();
        doReturn(List.of(enc)).when(encryptionService).decryptJson(any(), any(), eq("UserSelf"), eq("Self"), any());
        util.decryptObject(enc, null, org.egov.user.domain.model.User.class, selfRi);
        var enc2 = org.egov.user.domain.model.User.builder().uuid("o").pan("9|c").emailId("2|c").name("1|c").build();
        doReturn(List.of(enc2)).when(encryptionService).decryptJson(any(), any(), anyString(), anyString(), any());
        util.decryptObject(enc2, null, org.egov.user.domain.model.User.class,
                RequestInfo.builder().userInfo(User.builder().uuid("caller").type("EMPLOYEE").roles(List.of()).build()).build());
        assertEquals("BulkSearchResult", util.getKeyToDecrypt(List.of(enc, enc2), User.builder().build()).get("purpose"));
        var plain = org.egov.user.domain.model.User.builder().uuid("p").mobileNumber("plain").roles(new HashSet<>()).build();
        assertSame(plain, util.decryptObject(plain, "User", org.egov.user.domain.model.User.class, null));
    }

    @Test void encryptedFormatAndObjectDetectionBranches() throws Exception {
        assertFalse((Boolean) ReflectionTestUtils.invokeMethod(util, "isEncryptedFormat", (Object) null));
        assertFalse((Boolean) ReflectionTestUtils.invokeMethod(util, "isEncryptedFormat", "   "));
        assertFalse((Boolean) ReflectionTestUtils.invokeMethod(util, "isEncryptedFormat", "bad"));
        assertFalse((Boolean) ReflectionTestUtils.invokeMethod(util, "isEncryptedFormat", "a|b|c"));
        assertFalse((Boolean) ReflectionTestUtils.invokeMethod(util, "isEncryptedFormat", "x|"));
        assertTrue((Boolean) ReflectionTestUtils.invokeMethod(util, "isEncryptedFormat", "12|cipher"));

        assertFalse((Boolean) ReflectionTestUtils.invokeMethod(util, "isObjectEncrypted", (Object) null));
        assertFalse((Boolean) ReflectionTestUtils.invokeMethod(util, "isObjectEncrypted", List.of()));
        var encUser = org.egov.user.domain.model.User.builder().aadhaarNumber("1|enc").build();
        assertTrue((Boolean) ReflectionTestUtils.invokeMethod(util, "isObjectEncrypted", encUser));
        assertTrue((Boolean) ReflectionTestUtils.invokeMethod(util, "isObjectEncrypted", List.of(encUser)));
        assertFalse((Boolean) ReflectionTestUtils.invokeMethod(util, "isObjectEncrypted", "not-user"));
    }

    @Test void decryptRequestInfoPartialAndEnrichment() throws Exception {
        var enc = org.egov.user.domain.model.User.builder().uuid("u").emailId("2|c").roles(
                new HashSet<>(List.of(org.egov.user.domain.model.Role.builder().code("ADMIN").name("Admin").build()))).build();
        doReturn(List.of(enc)).when(encryptionService).decryptJson(any(), any(), anyString(), anyString(), any());
        RequestInfo partial = RequestInfo.builder().apiId("api").ver("1").ts(1L).build();
        util.decryptObject(enc, "User", org.egov.user.domain.model.User.class, partial);

        RequestInfo riRoles = RequestInfo.builder().userInfo(User.builder().uuid("op").type("EMPLOYEE")
                .roles(new ArrayList<>(List.of(Role.builder().code("EMPLOYEE").name("E").id(1L).build()))).build()).build();
        util.decryptObject(enc, null, org.egov.user.domain.model.User.class, riRoles);

        assertFalse(util.isUserDecryptingForSelf(List.of(enc, enc), User.builder().uuid("u").build()));
        assertFalse(util.isUserDecryptingForSelf(List.of(), User.builder().uuid("u").build()));
        assertFalse(util.isUserDecryptingForSelf(enc, null));
        assertEquals("SingleSearchResult", util.getKeyToDecrypt(enc, User.builder().uuid("other").build()).get("purpose"));
    }

    @Test void rolePreserveRestoreEdgeCases() throws Exception {
        var userNoUuid = org.egov.user.domain.model.User.builder().mobileNumber("3|c").roles(null).build();
        doReturn(List.of(userNoUuid)).when(encryptionService).decryptJson(any(), any(), anyString(), anyString(), any());
        util.decryptObject(userNoUuid, "User", org.egov.user.domain.model.User.class, null);

        var withUuid = org.egov.user.domain.model.User.builder().uuid("r1").mobileNumber("4|c").roles(new HashSet<>()).build();
        doReturn(List.of(withUuid)).when(encryptionService).decryptJson(any(), any(), anyString(), anyString(), any());
        util.decryptObject(withUuid, "User", org.egov.user.domain.model.User.class, null);

        var listTwo = List.of(
                org.egov.user.domain.model.User.builder().uuid("a").mobileNumber("5|c").roles(Set.of()).build(),
                org.egov.user.domain.model.User.builder().uuid("b").mobileNumber("6|c").build());
        doReturn(listTwo).when(encryptionService).decryptJson(any(), any(), anyString(), anyString(), any());
        util.decryptObject(listTwo, "User", org.egov.user.domain.model.User.class, null);

        ReflectionTestUtils.invokeMethod(util, "restoreRolesAfterDecryption", (Object) null, Map.of());
        ReflectionTestUtils.invokeMethod(util, "preserveRolesBeforeDecryption", "bad");
    }

    @Test void decryptEmptyListAfterEncryption() throws Exception {
        var enc = org.egov.user.domain.model.User.builder().mobileNumber("7|c").uuid("e").build();
        doReturn(Collections.emptyList()).when(encryptionService).decryptJson(any(), any(), anyString(), anyString(), any());
        assertNotNull(util.decryptObject(enc, "User", org.egov.user.domain.model.User.class, null));
    }

    @Test void selfDecrypt_listSizeAndEnrichmentBranches() throws Exception {
        var u1 = org.egov.user.domain.model.User.builder().uuid("a").build();
        var u2 = org.egov.user.domain.model.User.builder().uuid("b").build();
        assertFalse(util.isUserDecryptingForSelf(List.of(u1, u2), User.builder().uuid("a").build()));
        assertFalse(util.isUserDecryptingForSelf(
                org.egov.user.domain.model.User.builder().uuid(null).build(), User.builder().uuid("a").build()));
        assertTrue(util.isUserDecryptingForSelf(u1, User.builder().uuid("a").build()));
        ReflectionTestUtils.setField(util, "abacEnabled", true);
        assertEquals("SingleSearchResult",
                util.getKeyToDecrypt(u1, User.builder().uuid("other").build()).get("purpose"));
        assertEquals("BulkSearchResult",
                util.getKeyToDecrypt(List.of(u1, u2), User.builder().build()).get("purpose"));

        var enc = org.egov.user.domain.model.User.builder().uuid("e").mobileNumber("8|c").build();
        doReturn(List.of(enc)).when(encryptionService).decryptJson(any(), any(), anyString(), anyString(), any());
        RequestInfo riMatch = RequestInfo.builder().userInfo(User.builder().uuid("caller").type("EMPLOYEE")
                .roles(List.of(Role.builder().code("EMPLOYEE").name("E").id(2L).build())).build()).build();
        util.decryptObject(enc, "User", org.egov.user.domain.model.User.class, riMatch);

        var listMixed = List.of(
                org.egov.user.domain.model.User.builder().uuid("keep").mobileNumber("9|c").roles(Set.of()).build(),
                "not-user");
        doReturn(listMixed).when(encryptionService).decryptJson(any(), any(), anyString(), anyString(), any());
        util.decryptObject(listMixed, "User", org.egov.user.domain.model.User.class, null);

        var restored = org.egov.user.domain.model.User.builder().uuid("mapped").roles(null).build();
        ReflectionTestUtils.invokeMethod(util, "restoreRolesAfterDecryption", restored,
                Map.of("mapped", Set.of(org.egov.user.domain.model.Role.builder().code("R").build())));
        assertEquals(1, restored.getRoles().size());
    }

    @Test
    void restoreRoles_singleUserNoPreservedRolesAndPreserveException() {
        var user = org.egov.user.domain.model.User.builder().uuid("solo").roles(null).build();
        ReflectionTestUtils.invokeMethod(util, "restoreRolesAfterDecryption", user, Map.of());
        assertNotNull(user.getRoles());

        var userRestored = org.egov.user.domain.model.User.builder().uuid("solo2").roles(null).build();
        ReflectionTestUtils.invokeMethod(util, "restoreRolesAfterDecryption", userRestored,
                Map.of("solo2", Set.of(org.egov.user.domain.model.Role.builder().code("R").build())));

        Map<String, Set<org.egov.user.domain.model.Role>> preserved =
                ReflectionTestUtils.invokeMethod(util, "preserveRolesBeforeDecryption",
                        List.of(org.egov.user.domain.model.User.builder().uuid("p").roles(null).build()));
        assertTrue(preserved.containsKey("p"));

        User enrichUser = User.builder().uuid("caller").type("EMPLOYEE")
                .roles(List.of(Role.builder().code("OTHER").name("O").id(3L).build())).build();
        RequestInfo ri = RequestInfo.builder().userInfo(enrichUser).build();
        ReflectionTestUtils.invokeMethod(util, "getEncrichedandCopiedUserInfo", enrichUser);
        assertEquals("Address", util.getKeyToDecrypt(new Address(), enrichUser).get("key"));
    }

    @Test
    void encryptionDetectionPreserveRestore_andDecryptDefaults() throws Exception {
        assertFalse((Boolean) ReflectionTestUtils.invokeMethod(util, "isEncryptedFormat", "not-a-number|c"));
        var shortEnc = org.egov.user.domain.model.User.builder().name("1|x").build();
        assertTrue((Boolean) ReflectionTestUtils.invokeMethod(util, "isObjectEncrypted", shortEnc));
        var longEnc = org.egov.user.domain.model.User.builder().emailId("9|" + "c".repeat(20)).build();
        assertTrue((Boolean) ReflectionTestUtils.invokeMethod(util, "isObjectEncrypted", longEnc));

        ObjectMapper broken = mock(ObjectMapper.class);
        when(broken.valueToTree(any())).thenThrow(new RuntimeException("tree"));
        ReflectionTestUtils.setField(util, "objectMapper", broken);
        assertFalse((Boolean) ReflectionTestUtils.invokeMethod(util, "isUserObjectEncrypted",
                org.egov.user.domain.model.User.builder().uuid("u").build()));
        ReflectionTestUtils.setField(util, "objectMapper", objectMapper);

        ReflectionTestUtils.invokeMethod(util, "preserveRolesBeforeDecryption", List.of("bad-item"));
        var solo = org.egov.user.domain.model.User.builder().uuid("solo").mobileNumber("3|c").roles(null).build();
        ReflectionTestUtils.invokeMethod(util, "restoreRolesAfterDecryption", solo, Map.of());
        assertNotNull(solo.getRoles());
        ReflectionTestUtils.invokeMethod(util, "preserveRolesBeforeDecryption",
                org.egov.user.domain.model.User.builder().uuid(null).mobileNumber("4|c").build());
    }
}
