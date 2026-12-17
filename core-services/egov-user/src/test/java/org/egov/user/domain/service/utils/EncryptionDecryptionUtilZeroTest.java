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
class EncryptionDecryptionUtilZeroTest {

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
    void isEncryptedFormat_invalidKeyId() {
        assertFalse((Boolean) ReflectionTestUtils.invokeMethod(util, "isEncryptedFormat", "NaN|c"));
    }

    @Test
    void decrypt_unwrapSingleNonEmpty() throws Exception {
        var enc = org.egov.user.domain.model.User.builder().uuid("u").mobileNumber("1|c").build();
        var dec = org.egov.user.domain.model.User.builder().uuid("u").mobileNumber("p").build();
        doReturn(List.of(dec)).when(encryptionService).decryptJson(any(), any(), anyString(), anyString(), any());
        org.egov.user.domain.model.User out = util.decryptObject(enc, "User", org.egov.user.domain.model.User.class, null);
        assertEquals("p", out.getMobileNumber());
    }

    @Test
    void preserveRestore_listAndSingleRoleMaps() throws Exception {
        var withRoles = org.egov.user.domain.model.User.builder().uuid("a").mobileNumber("2|c")
                .roles(Set.of(org.egov.user.domain.model.Role.builder().code("R").build())).build();
        var dec = org.egov.user.domain.model.User.builder().uuid("a").roles(null).build();
        doReturn(List.of(dec)).when(encryptionService).decryptJson(any(), any(), anyString(), anyString(), any());
        util.decryptObject(withRoles, "User", org.egov.user.domain.model.User.class, null);

        var listItem = org.egov.user.domain.model.User.builder().uuid("b").mobileNumber("3|c").build();
        var decB = org.egov.user.domain.model.User.builder().uuid("b").roles(null).build();
        doReturn(List.of(decB)).when(encryptionService).decryptJson(any(), any(), anyString(), anyString(), any());
        util.decryptObject(List.of(listItem), "User", org.egov.user.domain.model.User.class, null);

        var solo = org.egov.user.domain.model.User.builder().uuid("c").roles(null).build();
        ReflectionTestUtils.invokeMethod(util, "restoreRolesAfterDecryption", solo, Map.of());
        assertNotNull(solo.getRoles());
    }

    @Test
    void selfDecrypt_andEnrichmentBranches() throws Exception {
        assertFalse(util.isUserDecryptingForSelf("not-user", User.builder().build()));
        assertFalse(util.isUserDecryptingForSelf(List.of(), User.builder().build()));
        assertTrue(util.isUserDecryptingForSelf(
                org.egov.user.domain.model.User.builder().uuid("x").build(), User.builder().uuid("X").build()));

        User caller = User.builder().uuid("op").type("EMPLOYEE")
                .roles(List.of(Role.builder().code("EMPLOYEE").name("E").id(1L).build())).build();
        ReflectionTestUtils.invokeMethod(util, "getEncrichedandCopiedUserInfo", caller);

        var enc = org.egov.user.domain.model.User.builder().mobileNumber("4|c").build();
        doReturn(List.of(enc)).when(encryptionService).decryptJson(any(), any(), anyString(), anyString(), any());
        util.decryptObject(enc, "User", org.egov.user.domain.model.User.class,
                RequestInfo.builder().userInfo(User.builder().uuid("z").type("CITIZEN").roles(List.of()).build()).build());
    }

    @Test
    void fieldEmptyString_skipsEncryptedDetection() {
        var user = org.egov.user.domain.model.User.builder().pan("").emailId("   ").build();
        assertFalse((Boolean) ReflectionTestUtils.invokeMethod(util, "isObjectEncrypted", user));
    }
}