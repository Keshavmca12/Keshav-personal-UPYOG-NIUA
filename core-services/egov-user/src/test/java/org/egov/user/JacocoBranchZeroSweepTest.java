package org.egov.user;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.egov.common.contract.request.RequestInfo;
import org.egov.common.contract.request.Role;
import org.egov.encryption.EncryptionService;
import org.egov.encryption.audit.AuditService;
import org.egov.user.domain.model.Address;
import org.egov.user.domain.model.LoggedInUserUpdatePasswordRequest;
import org.egov.user.domain.model.NonLoggedInUserUpdatePasswordRequest;
import org.egov.user.domain.model.User;
import org.egov.user.domain.model.enums.UserType;
import org.egov.user.domain.service.UserService;
import org.egov.user.domain.service.utils.EncryptionDecryptionUtil;
import org.egov.user.domain.service.utils.NotificationUtil;
import org.egov.user.persistence.repository.AddressRepository;
import org.egov.user.persistence.repository.FileStoreRepository;
import org.egov.user.persistence.repository.OtpRepository;
import org.egov.user.persistence.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestTemplate;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/** Targeted tests for remaining JaCoCo branch gaps. */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class JacocoBranchZeroSweepTest {

    private static final String PWD_REGEX = "((?=.*\\d)(?=.*[a-z])(?=.*[A-Z])(?=.*[@#$%])(?=\\S+$))";
    private static final String VALID_PASSWORD = "P@ssw0rd";

    @Mock private EncryptionService encryptionService;
    @Mock private AuditService auditService;
  @Mock private RestTemplate restTemplate;

    @Test
    void encryptionUtil_decryptPathsAndAbac() throws Exception {
        EncryptionDecryptionUtil util = new EncryptionDecryptionUtil(encryptionService);
        ReflectionTestUtils.setField(util, "auditService", auditService);
        ReflectionTestUtils.setField(util, "objectMapper", new ObjectMapper());
        ReflectionTestUtils.setField(util, "stateLevelTenantId", "pb");
        ReflectionTestUtils.setField(util, "abacEnabled", true);

        assertTrue(util.isUserDecryptingForSelf(
                org.egov.user.domain.model.User.builder().uuid("me").build(),
                org.egov.common.contract.request.User.builder().uuid("ME").build()));

        var enc = org.egov.user.domain.model.User.builder().uuid("solo").mobileNumber("1|cipher").build();
        doReturn(List.of(org.egov.user.domain.model.User.builder().uuid("solo").mobileNumber("plain").build()))
                .when(encryptionService).decryptJson(any(), any(), anyString(), anyString(), any());
        RequestInfo ri = RequestInfo.builder().userInfo(
                org.egov.common.contract.request.User.builder().uuid("solo").type("CITIZEN").roles(List.of()).build()).build();
        util.decryptObject(enc, "User", org.egov.user.domain.model.User.class, ri);

        Map<String, String> addressKey = util.getKeyToDecrypt(
                Address.builder().city("c").build(), org.egov.common.contract.request.User.builder().uuid("x").build());
        assertEquals("Address", addressKey.get("key"));

        ReflectionTestUtils.setField(util, "abacEnabled", false);
        Map<String, String> abacOff = util.getKeyToDecrypt(enc, org.egov.common.contract.request.User.builder().uuid("x").build());
        assertEquals("AbacDisabled", abacOff.get("purpose"));

        org.egov.common.contract.request.User withMatchingRole = org.egov.common.contract.request.User.builder()
                .uuid("op").type("EMPLOYEE")
                .roles(List.of(Role.builder().code("EMPLOYEE").name("E").id(1L).build())).build();
        ReflectionTestUtils.invokeMethod(util, "getEncrichedandCopiedUserInfo", withMatchingRole);

        var listItem = org.egov.user.domain.model.User.builder().uuid("z").mobileNumber("plain")
                .roles(null).build();
        ReflectionTestUtils.setField(listItem, "roles", null);
        util.decryptObject(List.of(listItem), "User", org.egov.user.domain.model.User.class, null);

        assertFalse((Boolean) ReflectionTestUtils.invokeMethod(util, "isUserObjectEncrypted",
                org.egov.user.domain.model.User.builder().name("").mobileNumber("plain").build()));
        assertFalse((Boolean) ReflectionTestUtils.invokeMethod(util, "isEncryptedFormat", "x"));
    }

    @Mock private UserRepository userRepo;
    @Mock private OtpRepository otpRepository;
    @Mock private FileStoreRepository fileRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private EncryptionDecryptionUtil encryptionDecryptionUtil;
    @Mock private AddressRepository addrRepo;
    @Mock private NotificationUtil notificationUtil;
    private UserService userService;

    @BeforeEach
    void userServiceSetup() {
        userService = new UserService(userRepo, otpRepository, fileRepository, passwordEncoder,
                encryptionDecryptionUtil, 90, false, false, PWD_REGEX, 15, 8, addrRepo);
        ReflectionTestUtils.setField(userService, "notificationUtil", notificationUtil);
        ReflectionTestUtils.setField(userService, "restTemplate", restTemplate);
        lenient().when(encryptionDecryptionUtil.encryptObject(any(), anyString(), any())).thenAnswer(i -> i.getArgument(0));
        lenient().when(encryptionDecryptionUtil.decryptObject(any(), any(), any(), any())).thenAnswer(i -> i.getArgument(0));
        lenient().when(passwordEncoder.encode(anyString())).thenReturn("enc");
        lenient().when(passwordEncoder.matches(anyString(), anyString())).thenReturn(true);
    }

  private RequestInfo ri() {
    return RequestInfo.builder().userInfo(org.egov.common.contract.request.User.builder()
                .id(1L).uuid("uuid-1").build()).build();
    }

    @Test
    void userService_remainingBranches() {
        ReflectionTestUtils.setField(userService, "isCitizenLoginOtpBased", true);
        User otpUser = User.builder().username("9876543210").password(VALID_PASSWORD).tenantId("pb")
                .type(UserType.CITIZEN).name("n").active(true)
                .roles(Set.of(org.egov.user.domain.model.Role.builder().code("C").build())).build();
        when(userRepo.isUserPresent(anyString(), anyString(), any())).thenReturn(false);
        when(userRepo.create(any())).thenAnswer(i -> i.getArgument(0));
        userService.createCitizen(otpUser, ri());
        assertEquals("9876543210", otpUser.getMobileNumber());

        assertDoesNotThrow(() -> ReflectionTestUtils.invokeMethod(userService, "validateUserRoles",
                User.builder().roles(Set.of(org.egov.user.domain.model.Role.builder().code("C").build())).build()));

        User existing = User.builder().uuid("u").tenantId("pb").type(UserType.CITIZEN).accountLocked(false)
                .username("u").password(VALID_PASSWORD)
                .roles(Set.of(org.egov.user.domain.model.Role.builder().code("C").build())).build();
        User updateNoUnlock = existing.toBuilder().accountLocked(false).password(VALID_PASSWORD).build();
        when(userRepo.findAll(any())).thenReturn(List.of(existing), List.of(updateNoUnlock));
        userService.updateWithoutOtpValidation(updateNoUnlock, ri());
        verify(userRepo, never()).resetFailedLoginAttemptsForUser(anyString());

        ReflectionTestUtils.setField(userService, "isCitizenLoginOtpBased", false);
        User citizen = User.builder().id(1L).uuid("u").username("u").tenantId("pb").type(UserType.CITIZEN)
                .password(VALID_PASSWORD).roles(Set.of(org.egov.user.domain.model.Role.builder().code("C").build())).build();
        when(userRepo.findAll(any())).thenReturn(List.of(citizen));
        userService.updatePasswordForLoggedInUser(LoggedInUserUpdatePasswordRequest.builder()
                .userName("u").tenantId("pb").type(UserType.CITIZEN)
                .existingPassword(VALID_PASSWORD).newPassword(VALID_PASSWORD).build());

        when(encryptionDecryptionUtil.decryptObject(any(), any(), any(), any())).thenReturn(citizen);
        when(otpRepository.validateOtp(any())).thenReturn(true);
        userService.updatePasswordForNonLoggedInUser(NonLoggedInUserUpdatePasswordRequest.builder()
                .userName("u").tenantId("pb").type(UserType.CITIZEN).otpReference("o").newPassword(VALID_PASSWORD).build(), ri());
    }

}