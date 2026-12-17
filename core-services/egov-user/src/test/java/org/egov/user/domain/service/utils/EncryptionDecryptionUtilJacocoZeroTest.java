package org.egov.user.domain.service.utils;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.egov.common.contract.request.RequestInfo;
import org.egov.common.contract.request.Role;
import org.egov.common.contract.request.User;
import org.egov.encryption.EncryptionService;
import org.egov.user.domain.model.Address;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Collections;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EncryptionDecryptionUtilJacocoZeroTest {

    @Mock private EncryptionService encryptionService;
    private EncryptionDecryptionUtil util;

    @BeforeEach
    void setUp() {
        util = new EncryptionDecryptionUtil(encryptionService);
        ReflectionTestUtils.setField(util, "objectMapper", new ObjectMapper());
        ReflectionTestUtils.setField(util, "stateLevelTenantId", "pb");
        ReflectionTestUtils.setField(util, "abacEnabled", true);
    }

    @Test
    void formatAndFieldScanBranches() {
        assertFalse((Boolean) ReflectionTestUtils.invokeMethod(util, "isEncryptedFormat", "x"));
        assertFalse((Boolean) ReflectionTestUtils.invokeMethod(util, "isEncryptedFormat", "0|"));
        assertTrue((Boolean) ReflectionTestUtils.invokeMethod(util, "isEncryptedFormat", "0|x"));
        assertTrue((Boolean) ReflectionTestUtils.invokeMethod(util, "isEncryptedFormat", "7|payload"));
        assertFalse((Boolean) ReflectionTestUtils.invokeMethod(util, "isUserObjectEncrypted",
                org.egov.user.domain.model.User.builder().emailId(null).mobileNumber("plain").build()));
        assertFalse((Boolean) ReflectionTestUtils.invokeMethod(util, "isUserObjectEncrypted",
                org.egov.user.domain.model.User.builder().name("").build()));
    }

    @Test
    void decryptUnwrapAndSelfBranches() throws Exception {
        var enc = org.egov.user.domain.model.User.builder().uuid("u").mobileNumber("1|c").build();
        doReturn(Collections.emptyList()).when(encryptionService).decryptJson(any(), any(), anyString(), anyString(), any());
        util.decryptObject(enc, "User", org.egov.user.domain.model.User.class, RequestInfo.builder().build());

        assertFalse(util.isUserDecryptingForSelf(
                org.egov.user.domain.model.User.builder().uuid("a").build(),
                User.builder().uuid("b").build()));
        assertFalse(util.isUserDecryptingForSelf(List.of(), User.builder().uuid("a").build()));
        assertTrue((Boolean) ReflectionTestUtils.invokeMethod(util, "isDecryptionForIndividualUser",
                org.egov.user.domain.model.User.builder().uuid("s").build()));
        assertFalse((Boolean) ReflectionTestUtils.invokeMethod(util, "isDecryptionForIndividualUser",
                Address.builder().city("c").build()));

        User noMatchType = User.builder().uuid("op").type("CITIZEN")
                .roles(List.of(Role.builder().code("OTHER").name("O").id(1L).build())).build();
        ReflectionTestUtils.invokeMethod(util, "getEncrichedandCopiedUserInfo", noMatchType);

        ReflectionTestUtils.invokeMethod(util, "preserveRolesBeforeDecryption",
                org.egov.user.domain.model.User.builder().uuid("keep").roles(Set.of()).build());

        var restored = org.egov.user.domain.model.User.builder().uuid("r").mobileNumber("2|c").build();
        doReturn(List.of(org.egov.user.domain.model.User.builder().uuid("other").build()))
                .when(encryptionService).decryptJson(any(), any(), anyString(), anyString(), any());
        util.decryptObject(restored, "User", org.egov.user.domain.model.User.class, null);

        var listRestore = List.of(org.egov.user.domain.model.User.builder().uuid("l").mobileNumber("3|c").build());
        doReturn(List.of(org.egov.user.domain.model.User.builder().uuid("l").build()))
                .when(encryptionService).decryptJson(any(), any(), anyString(), anyString(), any());
        util.decryptObject(listRestore, "User", org.egov.user.domain.model.User.class, null);

        assertFalse(util.isUserDecryptingForSelf(
                org.egov.user.domain.model.User.builder().uuid(null).build(),
                User.builder().uuid("a").build()));
    }
}