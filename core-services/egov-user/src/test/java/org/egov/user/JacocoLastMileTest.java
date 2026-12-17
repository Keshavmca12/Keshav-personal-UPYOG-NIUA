package org.egov.user;

import org.egov.encryption.EncryptionService;
import org.egov.user.domain.model.Address;
import org.egov.user.domain.model.Role;
import org.egov.user.domain.model.SecureUser;
import org.egov.user.domain.model.User;
import org.egov.user.domain.model.enums.UserType;
import org.egov.user.domain.service.TokenService;
import org.egov.user.domain.service.UserService;
import org.egov.user.domain.service.utils.EncryptionDecryptionUtil;
import org.egov.user.security.oauth2.custom.CustomOpaqueTokenGenerator;
import org.egov.user.security.oauth2.custom.authproviders.CustomAuthenticationProvider;
import org.egov.user.web.contract.UserSearchResponseContent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class JacocoLastMileTest {

    @Mock private EncryptionDecryptionUtil encryptionDecryptionUtil;

    @Test
    void userModel_remainingValidationBranches() {
        User validTenantOnly = User.builder().tenantId("pb").build();
        assertDoesNotThrow(validTenantOnly::validateUserModification);

        User corrOnly = User.builder().tenantId("pb")
                .correspondenceAddress(Address.builder().address("a").city("c").pinCode("1").build()).build();
        assertDoesNotThrow(corrOnly::validateUserModification);

        User nullAddrInSet = User.builder().tenantId("pb")
                .addresses(new HashSet<>(Collections.singleton(null))).build();
        assertFalse(nullAddrInSet.isAddressesInvalid());

        User sameUuid = User.builder().id(1L).uuid("u").loggedInUserId(1L).loggedInUserUuid("other").build();
        assertTrue(sameUuid.isLoggedInUserDifferentFromUpdatedUser());

        User corrOnlyList = User.builder()
                .correspondenceAddress(Address.builder().address("a").city("c").pinCode("1").build()).build();
        assertEquals(1, corrOnlyList.getPermanentAndCorrespondenceAddresses().size());

        User a = User.builder().id(1L).uuid("u1").username("a").tenantId("pb").build();
        User b = User.builder().id(2L).uuid("u2").username("b").tenantId("pb").build();
        assertNotEquals(a, b);
        assertNotEquals(a.hashCode(), b.hashCode());
    }

    @Test
    void encryptionUtil_preserveRestoreAndFormat() throws Exception {
        EncryptionService encService = mock(EncryptionService.class);
        EncryptionDecryptionUtil util = new EncryptionDecryptionUtil(encService);
        ReflectionTestUtils.setField(util, "objectMapper", new com.fasterxml.jackson.databind.ObjectMapper());
        ReflectionTestUtils.setField(util, "stateLevelTenantId", "pb");
        assertTrue((Boolean) ReflectionTestUtils.invokeMethod(util, "isEncryptedFormat", "1|cipher"));
        assertFalse((Boolean) ReflectionTestUtils.invokeMethod(util, "isEncryptedFormat", "1|"));

        ReflectionTestUtils.invokeMethod(util, "preserveRolesBeforeDecryption", List.of(
                User.builder().uuid("p").roles(Set.of(Role.builder().code("R").build())).build()));

        var enc = User.builder().uuid("z").mobileNumber("2|c").build();
        doReturn(List.of(User.builder().uuid("y").roles(null).build()))
                .when(encService).decryptJson(any(), any(), anyString(), anyString(), any());
        util.decryptObject(enc, "User", User.class, null);

        assertTrue(util.isUserDecryptingForSelf(
                List.of(User.builder().uuid("self").build()),
                org.egov.common.contract.request.User.builder().uuid("self").build()));
        assertTrue((Boolean) ReflectionTestUtils.invokeMethod(util, "isUserObjectEncrypted",
                User.builder().pan("4|secret").build()));
        var withUuid = User.builder().uuid("solo").mobileNumber("2|c").build();
        doReturn(List.of(User.builder().uuid("solo").build())).when(encService).decryptJson(any(), any(), anyString(), anyString(), any());
        util.decryptObject(withUuid, null, User.class,
                org.egov.common.contract.request.RequestInfo.builder()
                        .userInfo(org.egov.common.contract.request.User.builder().uuid("solo").build()).build());
    }

    @Test
    void userService_decryptAuthRolesBranches() {
        UserService us = new UserService(mock(org.egov.user.persistence.repository.UserRepository.class),
                mock(org.egov.user.persistence.repository.OtpRepository.class),
                mock(org.egov.user.persistence.repository.FileStoreRepository.class),
                mock(org.springframework.security.crypto.password.PasswordEncoder.class),
                encryptionDecryptionUtil, 90, false, false,
                "((?=.*\\d)(?=.*[a-z])(?=.*[A-Z])(?=.*[@#$%])(?=\\S+$))", 15, 8,
                mock(org.egov.user.persistence.repository.AddressRepository.class));
        User enc = User.builder().uuid("e").username("u").tenantId("t").build();
        var withRoles = org.egov.user.web.contract.auth.User.builder().uuid("a").id(1L).type("EMPLOYEE").tenantId("t")
                .roles(Set.of(new org.egov.user.web.contract.auth.Role("N", "EMP", "t"))).build();
        var nullRoles = org.egov.user.web.contract.auth.User.builder().uuid("a").id(1L).type("EMPLOYEE").tenantId("t")
                .roles(null).build();
        when(encryptionDecryptionUtil.decryptObject(any(), any(), any(), any())).thenReturn(List.of(enc));
        assertNotNull(us.decryptUserWithContext(enc, withRoles));
        assertNotNull(us.decryptUserWithContext(enc, nullRoles));
    }

    @Test
    void tokenAndOpaque_convertRoleStreams() throws Exception {
        var ctor = TokenService.class.getDeclaredConstructor(
                org.springframework.security.oauth2.server.authorization.OAuth2AuthorizationService.class,
                org.egov.user.persistence.repository.ActionRestRepository.class, UserService.class);
        ctor.setAccessible(true);
        TokenService ts = ctor.newInstance(
                mock(org.springframework.security.oauth2.server.authorization.OAuth2AuthorizationService.class),
                mock(org.egov.user.persistence.repository.ActionRestRepository.class), mock(UserService.class));
        org.egov.user.web.contract.auth.User withRoles = org.egov.user.web.contract.auth.User.builder().id(1L)
                .uuid("u").userName("n").active(true)
                .roles(Set.of(new org.egov.user.web.contract.auth.Role("N", "C", "pb"))).build();
        org.egov.user.domain.model.User domain = ReflectionTestUtils.invokeMethod(ts, "convertContractToDomainUser", withRoles);
        assertEquals(1, domain.getRoles().size());
        var domainRoles = org.egov.user.domain.model.User.builder().id(1L).username("n").active(true)
                .roles(Set.of(Role.builder().code("C").name("N").tenantId("pb").build())).build();
        org.egov.user.web.contract.auth.User back = ReflectionTestUtils.invokeMethod(ts, "convertToContractUser", domainRoles);
        assertEquals(1, back.getRoles().size());

        CustomOpaqueTokenGenerator gen = new CustomOpaqueTokenGenerator();
        assertNotNull(ReflectionTestUtils.invokeMethod(gen, "convertContractToDomainUser", withRoles));
        assertNotNull(ReflectionTestUtils.invokeMethod(gen, "convertToContractUser", domainRoles));
    }

    @Test
    void customAuthProvider_getUserRoleLogs() {
        CustomAuthenticationProvider p = new CustomAuthenticationProvider(mock(UserService.class));
        User withRoles = User.builder().id(1L).uuid("u").username("u").type(UserType.EMPLOYEE).tenantId("t")
                .roles(Set.of(Role.builder().code("E").name("E").tenantId("t").build()))
                .permanentAddress(Address.builder().city("City").build()).build();
        User nullRoles = User.builder().id(2L).uuid("u2").username("u2").type(UserType.CITIZEN).tenantId("t").roles(null).build();
        assertNotNull(ReflectionTestUtils.invokeMethod(p, "getUser", withRoles));
        assertNotNull(ReflectionTestUtils.invokeMethod(p, "getUser", nullRoles));
    }

    @Test
    void userSearchResponseContent_toUserBranches() {
        UserSearchResponseContent c = new UserSearchResponseContent();
        c.setPermanentPinCode("1");
        assertNotNull(c.toUser().getPermanentAddress());
        c.setCorrespondenceAddress("a");
        c.setGender("MALE");
        c.setBloodGroup("O+");
        assertEquals(org.egov.user.domain.model.enums.Gender.MALE, c.toUser().getGender());
    }

    @Test
    void secureUser_nullRolesListPath() {
        assertTrue(new SecureUser(org.egov.user.web.contract.auth.User.builder().userName("u").active(true).roles(null).build())
                .getRoleCodes().isEmpty());
        var withRoles = org.egov.user.web.contract.auth.User.builder().userName("u").active(true)
                .roles(Set.of(new org.egov.user.web.contract.auth.Role("N", "ADMIN", "pb"))).build();
        assertEquals(1, new SecureUser(withRoles).getRoleCodes().size());
    }
}