package org.egov.user.domain.service.utils;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.egov.common.contract.request.RequestInfo;
import org.egov.common.contract.request.Role;

import java.util.Collections;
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
class EncryptionDecryptionUtilBranchFinalTest {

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
    void selfDecryptAndKeyPurposeBranches() {
        assertFalse(util.isUserDecryptingForSelf(new Address(), User.builder().build()));
        assertFalse(util.isUserDecryptingForSelf(List.of(), User.builder().build()));
        assertFalse(util.isUserDecryptingForSelf(
                org.egov.user.domain.model.User.builder().uuid("a").build(), User.builder().uuid("b").build()));

        Map<String, String> emptyListKey = util.getKeyToDecrypt(List.of(), User.builder().build());
        assertEquals("User", emptyListKey.get("key"));

        var u1 = org.egov.user.domain.model.User.builder().uuid("1").build();
        var u2 = org.egov.user.domain.model.User.builder().uuid("2").build();
        Map<String, String> bulk = util.getKeyToDecrypt(List.of(u1, u2), User.builder().uuid("x").build());
        assertEquals("BulkSearchResult", bulk.get("purpose"));

        User typeMatch = User.builder().uuid("op").type("EMPLOYEE")
                .roles(List.of(Role.builder().code("EMPLOYEE").name("E").id(1L).build())).build();
        ReflectionTestUtils.invokeMethod(util, "getEncrichedandCopiedUserInfo", typeMatch);
    }

    @Test
    void preserveNonNullRoleCopyOnPlainList() {
        var item = org.egov.user.domain.model.User.builder().uuid("z").mobileNumber("plain")
                .roles(new HashSet<>(Set.of(org.egov.user.domain.model.Role.builder().code("R").build()))).build();
        util.decryptObject(List.of(item), "User", org.egov.user.domain.model.User.class, null);
        assertEquals(1, item.getRoles().size());
    }

    @Test
    void decryptThrowsCustomException() throws Exception {
        var enc = org.egov.user.domain.model.User.builder().mobileNumber("1|c").build();
        doThrow(new RuntimeException("boom")).when(encryptionService).decryptJson(any(), any(), anyString(), anyString(), any());
        assertThrows(CustomException.class, () -> util.decryptObject(enc, "User", org.egov.user.domain.model.User.class, null));
    }

    @Test
    void isEncryptedFormat_allBranches() {
        assertTrue((Boolean) ReflectionTestUtils.invokeMethod(util, "isEncryptedFormat", "3|secret"));
        assertFalse((Boolean) ReflectionTestUtils.invokeMethod(util, "isEncryptedFormat", "-1|secret"));
        assertFalse((Boolean) ReflectionTestUtils.invokeMethod(util, "isEncryptedFormat", "3|"));
        assertFalse((Boolean) ReflectionTestUtils.invokeMethod(util, "isEncryptedFormat", "bad|x"));
        assertTrue((Boolean) ReflectionTestUtils.invokeMethod(util, "isUserObjectEncrypted",
                org.egov.user.domain.model.User.builder().emailId("2|enc").build()));
        assertFalse((Boolean) ReflectionTestUtils.invokeMethod(util, "isObjectEncrypted", List.of()));
        assertTrue((Boolean) ReflectionTestUtils.invokeMethod(util, "isObjectEncrypted",
                org.egov.user.domain.model.User.builder().mobileNumber("1|c").build()));
    }

    @Test
    void moreDecryptBranches() throws Exception {
        assertTrue((Boolean) ReflectionTestUtils.invokeMethod(util, "isDecryptionForIndividualUser",
                org.egov.user.domain.model.User.builder().build()));
        assertFalse((Boolean) ReflectionTestUtils.invokeMethod(util, "isDecryptionForIndividualUser",
                List.of(org.egov.user.domain.model.User.builder().build(), org.egov.user.domain.model.User.builder().build())));

        var encList = org.egov.user.domain.model.User.builder().uuid("w").mobileNumber("1|c").build();
        doReturn(Collections.emptyList()).when(encryptionService).decryptJson(any(), any(), anyString(), anyString(), any());
        util.decryptObject(encList, "User", org.egov.user.domain.model.User.class, RequestInfo.builder().build());

        org.egov.common.contract.request.User authNoTypeRole = org.egov.common.contract.request.User.builder()
                .uuid("u").type(null).roles(List.of(Role.builder().code("X").name("X").id(1L).build())).build();
        ReflectionTestUtils.invokeMethod(util, "getEncrichedandCopiedUserInfo", authNoTypeRole);
    }

    @Test
    void encryptedRestoreInitWhenUuidNotInMap() throws Exception {
        var enc = org.egov.user.domain.model.User.builder().uuid("keep").mobileNumber("2|c").build();
        doReturn(List.of(org.egov.user.domain.model.User.builder().uuid("other").roles(null).build()))
                .when(encryptionService).decryptJson(any(), any(), anyString(), anyString(), any());
        util.decryptObject(enc, "User", org.egov.user.domain.model.User.class, null);
    }
}