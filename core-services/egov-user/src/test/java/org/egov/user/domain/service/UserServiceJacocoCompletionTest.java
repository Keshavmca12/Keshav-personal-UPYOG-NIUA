package org.egov.user.domain.service;

import org.egov.common.contract.request.RequestInfo;
import org.egov.tracer.model.CustomException;
import org.egov.user.domain.exception.OtpValidationPendingException;
import org.egov.user.domain.exception.UserNotFoundException;
import org.egov.user.domain.model.Address;
import org.egov.user.domain.model.LoggedInUserUpdatePasswordRequest;
import org.egov.user.domain.model.Role;
import org.egov.user.domain.model.User;
import org.egov.user.domain.model.UserSearchCriteria;
import org.egov.user.domain.model.enums.AddressType;
import org.egov.user.domain.model.enums.UserType;
import org.egov.user.domain.service.utils.EncryptionDecryptionUtil;
import org.egov.user.domain.service.utils.NotificationUtil;
import org.egov.user.persistence.repository.*;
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

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class UserServiceJacocoCompletionTest {

    private static final String PWD_REGEX = "((?=.*\\d)(?=.*[a-z])(?=.*[A-Z])(?=.*[@#$%])(?=\\S+$))";
    private static final String VALID_PASSWORD = "P@ssw0rd1";

    @Mock private UserRepository userRepository;
    @Mock private OtpRepository otpRepository;
    @Mock private FileStoreRepository fileRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private EncryptionDecryptionUtil encryptionDecryptionUtil;
    @Mock private AddressRepository addressRepository;
    @Mock private NotificationUtil notificationUtil;
    @Mock private RestTemplate restTemplate;
    private UserService userService;

    @BeforeEach
    void setUp() {
        userService = new UserService(userRepository, otpRepository, fileRepository, passwordEncoder,
                encryptionDecryptionUtil, 90, false, false, PWD_REGEX, 15, 8, addressRepository);
        ReflectionTestUtils.setField(userService, "notificationUtil", notificationUtil);
        ReflectionTestUtils.setField(userService, "restTemplate", restTemplate);
        ReflectionTestUtils.setField(userService, "createUserValidateName", true);
        lenient().when(encryptionDecryptionUtil.encryptObject(any(), anyString(), any())).thenAnswer(i -> i.getArgument(0));
        lenient().when(encryptionDecryptionUtil.decryptObject(any(), any(), any(), any())).thenAnswer(i -> i.getArgument(0));
        lenient().when(passwordEncoder.encode(anyString())).thenAnswer(i -> "enc");
        lenient().when(passwordEncoder.matches(anyString(), anyString())).thenReturn(true);
    }

    private static RequestInfo ri() {
        return RequestInfo.builder().userInfo(org.egov.common.contract.request.User.builder()
                .id(1L).uuid("uuid-1").build()).build();
    }

    @Test
    void getUniqueUser_rejectsBlankMandatoryFields() {
        assertThrows(UserNotFoundException.class,
                () -> userService.getUniqueUser("", "pb", UserType.CITIZEN, ri()));
        assertThrows(UserNotFoundException.class,
                () -> userService.getUniqueUser("u", "", UserType.CITIZEN, ri()));
        assertThrows(UserNotFoundException.class,
                () -> userService.getUniqueUser("u", "pb", null, ri()));
    }

    @Test
    void getStateLevelTenant_nonCitizenReturnsSameTenant() {
        String tenant = ReflectionTestUtils.invokeMethod(userService, "getStateLevelTenantForCitizen", "pb", UserType.EMPLOYEE);
        assertEquals("pb", tenant);
    }

    @Test
    void updateUserV2_unlockResetsAttempts() {
        User existing = User.builder().uuid("u").tenantId("pb").type(UserType.CITIZEN).accountLocked(true)
                .username("u").password(VALID_PASSWORD).roles(Set.of(Role.builder().code("C").build())).build();
        User unlock = existing.toBuilder().accountLocked(false).password(VALID_PASSWORD).build();
        when(userRepository.findAll(any())).thenReturn(List.of(existing), List.of(unlock));
        userService.updateUserV2(unlock, ri());
        verify(userRepository).resetFailedLoginAttemptsForUser("u");
    }

    @Test
    void setFileStoreUrls_skipsUsersWithoutPhoto() throws Exception {
        User noPhoto = User.builder().uuid("u").tenantId("pb").photo(null).build();
        ReflectionTestUtils.invokeMethod(userService, "setFileStoreUrlsByFileStoreIds", List.of(noPhoto));
        verify(fileRepository, never()).getUrlByFileStoreId(anyString(), anyList());
    }

    @Test
    void resetFailedLoginAttempts_contractUserUuid() {
        userService.resetFailedLoginAttempts(
                org.egov.user.web.contract.auth.User.builder().uuid("u").build());
        verify(userRepository).resetFailedLoginAttemptsForUser("u");
    }

    @Test
    void conditionallyValidateOtp_invalidOtpThrows() {
        User user = User.builder().otpValidationMandatory(true).otpReference("bad")
                .mobileNumber("9").tenantId("pb").type(UserType.CITIZEN).build();
        when(otpRepository.validateOtp(any())).thenReturn(false);
        assertThrows(OtpValidationPendingException.class,
                () -> ReflectionTestUtils.invokeMethod(userService, "conditionallyValidateOtp", user));
    }

    @Test
    void updateWithoutOtpValidation_unlockResetsAttempts() {
        User existing = User.builder().id(1L).uuid("u").tenantId("pb.city").type(UserType.CITIZEN)
                .accountLocked(true).username("u").password(VALID_PASSWORD)
                .roles(Set.of(Role.builder().code("C").build())).build();
        User unlock = existing.toBuilder().accountLocked(false).password(VALID_PASSWORD).build();
        when(userRepository.findAll(any())).thenReturn(List.of(existing), List.of(unlock));
        userService.updateWithoutOtpValidation(unlock, ri());
        verify(userRepository).resetFailedLoginAttemptsForUser("u");
    }

    @Test
    void validateUserRoles_emptyNonNullRoles() {
        assertThrows(org.egov.user.domain.exception.AtleastOneRoleCodeException.class,
                () -> ReflectionTestUtils.invokeMethod(userService, "validateUserRoles",
                        User.builder().roles(Set.of()).build()));
    }

    @Test
    void getStateLevelTenantForCitizen_splitsCityTenant() {
        String tenant = ReflectionTestUtils.invokeMethod(userService, "getStateLevelTenantForCitizen",
                "pb.amritsar", UserType.CITIZEN);
        assertEquals("pb", tenant);
    }

    @Test
    void setFileStoreUrls_successfulMapping() throws Exception {
        User withPhoto = User.builder().uuid("u").tenantId("pb").photo("fs").build();
        when(fileRepository.getUrlByFileStoreId(eq("pb"), anyList())).thenReturn(Map.of("fs", "http://x"));
        ReflectionTestUtils.invokeMethod(userService, "setFileStoreUrlsByFileStoreIds", List.of(withPhoto));
        assertEquals("http://x", withPhoto.getPhoto());
    }

    @Test
    void createAddress_mandatoryFieldsWhenEnabled() {
        ReflectionTestUtils.setField(userService, "addressMandatoryFieldsEnabled", true);
        when(userRepository.getUserIdByUuid("uuid")).thenReturn(2L);
        Address incomplete = Address.builder().type(AddressType.PERMANENT).city("").build();
        assertThrows(CustomException.class, () -> userService.createAddress("uuid", incomplete));
    }

    @Test
    void validatePassword_lengthBounds() {
        assertThrows(CustomException.class, () -> userService.validatePassword("S1@a"));
    }

    @Test
    void decryptUserWithContext_mapsAuthRolesWithTenant() {
        User encrypted = User.builder().uuid("1").build();
        org.egov.user.web.contract.auth.User auth = org.egov.user.web.contract.auth.User.builder()
                .uuid("1").id(1L).type("EMPLOYEE").tenantId("pb")
                .roles(Set.of(new org.egov.user.web.contract.auth.Role("Admin", "ADMIN", "pb"))).build();
        when(encryptionDecryptionUtil.decryptObject(anyList(), eq("User"), eq(User.class), any()))
                .thenReturn(List.of(User.builder().username("plain").build()));
        assertEquals("plain", userService.decryptUserWithContext(encrypted, auth).getUsername());
    }

    @Test
    void partialUpdate_skipsEmailWhenOldEmailBlank() {
        User existing = User.builder().id(1L).uuid("u").emailId("").loggedInUserId(1L).loggedInUserUuid("u")
                .username("user").tenantId("t").type(UserType.CITIZEN).password(VALID_PASSWORD)
                .roles(Set.of(Role.builder().code("C").build())).build();
        User updated = existing.toBuilder().emailId("new@e.com").build();
        when(userRepository.findAll(any())).thenReturn(List.of(existing), List.of(updated));
        userService.partialUpdate(updated, ri());
        verify(notificationUtil, never()).sendEmail(any(), any(), any());
    }

    @Test
    void setFileStoreUrls_appliesResolvedUrl() throws Exception {
        User withPhoto = User.builder().uuid("u").tenantId("pb").photo("fs-id").build();
        when(fileRepository.getUrlByFileStoreId(eq("pb"), anyList())).thenReturn(Map.of("fs-id", "http://file"));
        ReflectionTestUtils.invokeMethod(userService, "setFileStoreUrlsByFileStoreIds", List.of(withPhoto));
        assertEquals("http://file", withPhoto.getPhoto());
    }

    @Test
    void validatePassword_exceedsMaxLength() {
        assertThrows(CustomException.class, () -> userService.validatePassword("A1@bbbbbbbbbbbbbbb"));
    }

    @Test
    void resetFailedLoginAttempts_nullUserSkipsRepository() {
        userService.resetFailedLoginAttempts((User) null);
        verify(userRepository, never()).resetFailedLoginAttemptsForUser(anyString());
    }

    @Test
    void updateDigilockerId_mismatchThrows() {
        User existing = User.builder().id(1L).uuid("u").digilockerid("d1").tenantId("pb").type(UserType.CITIZEN)
                .password(VALID_PASSWORD).roles(Set.of(Role.builder().code("C").build())).build();
        User mismatch = User.builder().digilockerid("d2").otpReference("o").build();
        assertThrows(IllegalArgumentException.class, () -> userService.updateDigilockerID(mismatch, existing, ri()));
    }

    @Test
    void conditionallyValidateOtp_successPath() {
        User user = User.builder().otpValidationMandatory(true).otpReference("o")
                .mobileNumber("9").tenantId("pb").type(UserType.CITIZEN).build();
        when(otpRepository.validateOtp(any())).thenReturn(true);
        assertDoesNotThrow(() -> ReflectionTestUtils.invokeMethod(userService, "conditionallyValidateOtp", user));
    }

    @Test
    void validateUserRoles_nullRolesThrows() {
        assertThrows(org.egov.user.domain.exception.AtleastOneRoleCodeException.class,
                () -> ReflectionTestUtils.invokeMethod(userService, "validateUserRoles",
                        User.builder().roles(null).build()));
    }

    @Test
    void decryptUserWithContext_nullAuthRoles() {
        User encrypted = User.builder().uuid("1").build();
        org.egov.user.web.contract.auth.User auth = org.egov.user.web.contract.auth.User.builder()
                .uuid("1").id(1L).type("EMPLOYEE").tenantId("pb").roles(null).build();
        when(encryptionDecryptionUtil.decryptObject(anyList(), eq("User"), eq(User.class), any()))
                .thenReturn(List.of(User.builder().username("plain").build()));
        assertEquals("plain", userService.decryptUserWithContext(encrypted, auth).getUsername());
    }

    @Test
    void updatePassword_otpFlagsThrow() {
        User citizen = User.builder().id(1L).uuid("u").username("u").tenantId("pb").type(UserType.CITIZEN)
                .password(VALID_PASSWORD).roles(Set.of(Role.builder().code("C").build())).build();
        when(userRepository.findAll(any())).thenReturn(List.of(citizen));
        ReflectionTestUtils.setField(userService, "isCitizenLoginOtpBased", true);
        assertThrows(org.egov.user.domain.exception.InvalidUpdatePasswordRequestException.class,
                () -> userService.updatePasswordForLoggedInUser(LoggedInUserUpdatePasswordRequest.builder()
                        .userName("u").tenantId("pb").type(UserType.CITIZEN).existingPassword(VALID_PASSWORD)
                        .newPassword(VALID_PASSWORD).build()));
        ReflectionTestUtils.setField(userService, "isCitizenLoginOtpBased", false);
        ReflectionTestUtils.setField(userService, "isEmployeeLoginOtpBased", true);
        User employee = citizen.toBuilder().type(UserType.EMPLOYEE).roles(Set.of(Role.builder().code("E").build())).build();
        when(userRepository.findAll(any())).thenReturn(List.of(employee));
        assertThrows(org.egov.user.domain.exception.InvalidUpdatePasswordRequestException.class,
                () -> userService.updatePasswordForLoggedInUser(LoggedInUserUpdatePasswordRequest.builder()
                        .userName("u").tenantId("pb").type(UserType.EMPLOYEE).existingPassword(VALID_PASSWORD)
                        .newPassword(VALID_PASSWORD).build()));
    }

    @Test
    void enrichCitizenDigilockerMobileWhenOtpDisabled() {
        ReflectionTestUtils.setField(userService, "isCitizenLoginOtpBased", false);
        User digi = User.builder().username("9876543210").password(VALID_PASSWORD).tenantId("pb.city")
                .type(UserType.CITIZEN).digilockerRegistration(true).name("n").active(true)
                .roles(Set.of(Role.builder().code("C").build())).build();
        when(userRepository.isUserPresent(anyString(), anyString(), any())).thenReturn(false);
        when(userRepository.create(any())).thenAnswer(i -> i.getArgument(0));
        userService.createCitizen(digi, ri());
        assertEquals("9876543210", digi.getMobileNumber());
    }
}