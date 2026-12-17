package org.egov.user.domain.service;

import org.egov.common.contract.request.RequestInfo;
import org.egov.tracer.model.CustomException;
import org.egov.user.domain.exception.AtleastOneRoleCodeException;
import org.egov.user.domain.exception.InvalidUpdatePasswordRequestException;
import org.egov.user.domain.exception.OtpValidationPendingException;
import org.egov.user.domain.exception.UserNameNotValidException;
import org.egov.user.domain.exception.UserNotFoundException;
import org.egov.user.domain.model.*;
import org.egov.user.persistence.dto.FailedLoginAttempt;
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
import org.springframework.security.authentication.BadCredentialsException;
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
class UserServiceBranchGapTest {

    private static final String PWD_REGEX = "((?=.*\\d)(?=.*[a-z])(?=.*[A-Z])(?=.*[@#$%])(?=\\S+$))";
    private static final String VALID_PASSWORD = "P@ssw0rd";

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
        ReflectionTestUtils.setField(userService, "maxInvalidLoginAttemptsPeriod", 60L);
        ReflectionTestUtils.setField(userService, "maxInvalidLoginAttempts", 2L);
        ReflectionTestUtils.setField(userService, "accountUnlockCoolDownPeriod", 30L);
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
    void getUniqueUser_nullType_andSkipDecrypt() {
        assertThrows(UserNotFoundException.class,
                () -> userService.getUniqueUser("u", "t", null, ri()));
        User enc = User.builder().username("u").build();
        when(userRepository.findAll(any())).thenReturn(List.of(enc));
        RequestInfo authRi = RequestInfo.builder().userInfo(null).build();
        assertSame(enc, userService.getUniqueUser("u", "t", UserType.EMPLOYEE, authRi));
    }

    @Test
    void decryptUserWithContext_nullRolesOnAuthUser() {
        User encrypted = User.builder().uuid("1").build();
        org.egov.user.web.contract.auth.User auth = org.egov.user.web.contract.auth.User.builder()
                .uuid("1").id(1L).type("CITIZEN").tenantId("t").roles(null).build();
        when(encryptionDecryptionUtil.decryptObject(anyList(), eq("User"), eq(User.class), any()))
                .thenReturn(List.of(User.builder().username("d").build()));
        assertEquals("d", userService.decryptUserWithContext(encrypted, auth).getUsername());
    }

    @Test
    void partialUpdate_emailBranches() {
        User existing = User.builder().id(1L).uuid("u").emailId("old@e.com").loggedInUserId(1L).loggedInUserUuid("u")
                .username("user").tenantId("t").type(UserType.CITIZEN).password(VALID_PASSWORD)
                .roles(Set.of(Role.builder().code("C").build())).build();
        when(userRepository.findAll(any())).thenReturn(List.of(existing), List.of(existing));
        User sameEmail = existing.toBuilder().emailId("OLD@e.com").build();
        userService.partialUpdate(sameEmail, ri());
        verify(notificationUtil, never()).sendEmail(any(), any(), any());

        when(userRepository.findAll(any())).thenReturn(List.of(existing), List.of(existing.toBuilder().emailId(null).build()));
        userService.partialUpdate(existing.toBuilder().name("new").build(), ri());
        verify(notificationUtil, never()).sendEmail(any(), any(), any());
    }

    @Test
    void partialUpdate_sendsEmailOnChange() {
        User existing = User.builder().id(1L).uuid("u").emailId("old@e.com").loggedInUserId(1L).loggedInUserUuid("u")
                .username("user").tenantId("t").type(UserType.CITIZEN).password(VALID_PASSWORD)
                .roles(Set.of(Role.builder().code("C").build())).build();
        User updated = existing.toBuilder().id(1L).emailId("new@e.com").build();
        when(userRepository.findAll(any())).thenReturn(List.of(existing), List.of(updated));
        userService.partialUpdate(updated, ri());
        verify(notificationUtil).sendEmail(any(), any(), any());
    }

    @Test
    void passwordUpdate_otpBasedFlags() {
        ReflectionTestUtils.setField(userService, "isCitizenLoginOtpBased", true);
        User citizen = User.builder().username("c").tenantId("t").type(UserType.CITIZEN).id(1L).uuid("u").build();
        when(userRepository.findAll(any())).thenReturn(List.of(citizen));
        final LoggedInUserUpdatePasswordRequest citizenReq = LoggedInUserUpdatePasswordRequest.builder()
                .userName("c").tenantId("t").type(UserType.CITIZEN).existingPassword("e").newPassword(VALID_PASSWORD).build();
        assertThrows(InvalidUpdatePasswordRequestException.class, () -> userService.updatePasswordForLoggedInUser(citizenReq));

        ReflectionTestUtils.setField(userService, "isCitizenLoginOtpBased", false);
        ReflectionTestUtils.setField(userService, "isEmployeeLoginOtpBased", true);
        User emp = citizen.toBuilder().type(UserType.EMPLOYEE).build();
        when(userRepository.findAll(any())).thenReturn(List.of(emp));
        final LoggedInUserUpdatePasswordRequest employeeReq = LoggedInUserUpdatePasswordRequest.builder()
                .userName("c").tenantId("t").type(UserType.EMPLOYEE)
                .existingPassword("e").newPassword(VALID_PASSWORD).build();
        assertThrows(InvalidUpdatePasswordRequestException.class, () -> userService.updatePasswordForLoggedInUser(employeeReq));
    }

    @Test
    void nonLoggedInPasswordUpdate_otpBasedDisabledFlows() {
        ReflectionTestUtils.setField(userService, "isCitizenLoginOtpBased", true);
        User citizen = User.builder().username("c").tenantId("t").type(UserType.CITIZEN).id(1L).uuid("u").build();
        when(userRepository.findAll(any())).thenReturn(List.of(citizen));
        final NonLoggedInUserUpdatePasswordRequest citizenReq = NonLoggedInUserUpdatePasswordRequest.builder()
                .userName("c").tenantId("t").type(UserType.CITIZEN).otpReference("o").newPassword(VALID_PASSWORD).build();
        assertThrows(InvalidUpdatePasswordRequestException.class,
                () -> userService.updatePasswordForNonLoggedInUser(citizenReq, ri()));

        ReflectionTestUtils.setField(userService, "isCitizenLoginOtpBased", false);
        ReflectionTestUtils.setField(userService, "isEmployeeLoginOtpBased", true);
        User emp = citizen.toBuilder().type(UserType.EMPLOYEE).build();
        when(userRepository.findAll(any())).thenReturn(List.of(emp));
        final NonLoggedInUserUpdatePasswordRequest employeeReq = NonLoggedInUserUpdatePasswordRequest.builder()
                .userName("c").tenantId("t").type(UserType.EMPLOYEE)
                .otpReference("o").newPassword(VALID_PASSWORD).build();
        assertThrows(InvalidUpdatePasswordRequestException.class,
                () -> userService.updatePasswordForNonLoggedInUser(employeeReq, ri()));
    }

    @Test
    void resetFailedAttempts_nullGuards() {
        userService.resetFailedLoginAttempts((User) null);
        userService.resetFailedLoginAttempts(User.builder().uuid(null).build());
        userService.resetFailedLoginAttempts((org.egov.user.web.contract.auth.User) null);
        verify(userRepository, never()).resetFailedLoginAttemptsForUser(anyString());
    }

    @Test
    void createAddress_validationAndDuplicateType() {
        when(userRepository.getUserIdByUuid("uuid")).thenReturn(1L);
        ReflectionTestUtils.setField(userService, "addressMandatoryFieldsEnabled", true);
        Address bad = Address.builder().type(AddressType.PERMANENT).city("").build();
        assertThrows(CustomException.class, () -> userService.createAddress("uuid", bad));

        ReflectionTestUtils.setField(userService, "addressMandatoryFieldsEnabled", false);
        when(addressRepository.getAddressV2(any())).thenReturn(List.of(Address.builder().id(1L).build()));
        Address perm = Address.builder().type(AddressType.PERMANENT).tenantId("pb").address("a").city("c").pinCode("1").build();
        assertThrows(IllegalArgumentException.class, () -> userService.createAddress("uuid", perm));
    }

    @Test
    void createCitizen_otpAndDigilockerBranches() {
        ReflectionTestUtils.setField(userService, "isCitizenLoginOtpBased", true);
        User bad = User.builder().username("notnumeric").tenantId("pb.city").type(UserType.CITIZEN).build();
        assertThrows(UserNameNotValidException.class, () -> userService.createCitizen(bad, ri()));
        User ok = User.builder().username("9876543210").password(VALID_PASSWORD).tenantId("pb.city")
                .type(UserType.CITIZEN).mobileNumber("9876543210").name("n").active(true).otpReference("o")
                .roles(Set.of(Role.builder().code("C").build())).build();
        ok.setMobileValidationMandatory(true);
        when(userRepository.isUserPresent(anyString(), anyString(), any())).thenReturn(false);
        when(userRepository.create(any())).thenAnswer(i -> i.getArgument(0));
        assertNotNull(userService.createCitizen(ok, ri()));
    }

    @Test
    void handleFailedLogin_locksAccount() {
        User u = User.builder().uuid("uuid-1").username("u").tenantId("t").type(UserType.CITIZEN)
                .password(VALID_PASSWORD).accountLocked(false).roles(Set.of(Role.builder().code("C").build())).build();
        when(userRepository.fetchFailedAttemptsByUserAndTime(eq("uuid-1"), anyLong()))
                .thenReturn(List.of(new FailedLoginAttempt("uuid-1", "1.1.1.1", 1L, true)));
        User locked = u.toBuilder().accountLocked(true).password(null).accountLockedDate(1L).build();
        when(userRepository.findAll(any())).thenReturn(List.of(u), List.of(locked), List.of(locked));
        assertThrows(BadCredentialsException.class, () -> userService.handleFailedLogin(u, "9.9.9.9", ri()));
        userService.handleFailedLogin(User.builder().uuid(null).build(), "ip", ri());
    }

    @Test
    void conditionallyValidateOtp_andRoles_andUnlockPaths() {
        User withOtp = User.builder().username("9988776655").name("N").mobileNumber("9988776655").active(true)
                .type(UserType.CITIZEN).tenantId("t").roles(Set.of(Role.builder().code("C").build()))
                .otpValidationMandatory(true).otpReference("bad").password(VALID_PASSWORD).build();
        withOtp.setMobileValidationMandatory(true);
        when(otpRepository.validateOtp(any())).thenReturn(false);
        when(userRepository.isUserPresent(any(), any(), any())).thenReturn(false);
        when(userRepository.create(any())).thenAnswer(i -> i.getArgument(0));
        assertThrows(OtpValidationPendingException.class, () -> userService.createUser(withOtp, ri()));

        User existing = User.builder().uuid("uuid-x").tenantId("t").type(UserType.CITIZEN).username("u")
                .password(VALID_PASSWORD).roles(Set.of(Role.builder().code("C").build())).build();
        when(userRepository.findAll(any())).thenReturn(List.of(existing));
        User noRoles = existing.toBuilder().roles(Set.of()).build();
        assertThrows(AtleastOneRoleCodeException.class, () -> userService.updateWithoutOtpValidation(noRoles, ri()));

        User locked = User.builder().uuid("u").tenantId("t").type(UserType.CITIZEN).accountLocked(true)
                .username("u").password(VALID_PASSWORD).roles(Set.of(Role.builder().code("C").build())).build();
        User unlock = locked.toBuilder().accountLocked(false).build();
        when(userRepository.findAll(any())).thenReturn(List.of(locked), List.of(unlock));
        userService.updateWithoutOtpValidation(unlock, ri());
        assertTrue(userService.isAccountUnlockAble(locked.toBuilder().accountLocked(false).build()));
    }

    @Test
    void createUserV2_passwordBranches_andUpdateUnlock() {
        User u = User.builder().username("9999888877").name("N").mobileNumber("9999888877").active(true)
                .type(UserType.CITIZEN).tenantId("t").roles(Set.of(Role.builder().code("C").build()))
                .uuid("new").build();
        u.setMobileValidationMandatory(true);
        when(userRepository.isUserPresent(anyString(), anyString(), any())).thenReturn(false);
        when(userRepository.createWithAddressV2(any())).thenAnswer(i -> i.getArgument(0));
        userService.createUserWithAddressV2(u, ri());

        u = u.toBuilder().password(VALID_PASSWORD).build();
        userService.createUserWithAddressV2(u, ri());

        User locked = User.builder().uuid("u").tenantId("t").type(UserType.CITIZEN).accountLocked(true)
                .username("u").password(VALID_PASSWORD).roles(Set.of(Role.builder().code("C").build())).build();
        User unlock = locked.toBuilder().accountLocked(false).build();
        when(userRepository.findAll(any())).thenReturn(List.of(locked), List.of(unlock));
        userService.updateUserV2(unlock, ri());
        verify(userRepository).resetFailedLoginAttemptsForUser("u");
    }

    @Test
    void getUniqueUser_decryptFailureAndDuplicate() {
        User enc = User.builder().username("u").tenantId("pb").type(UserType.EMPLOYEE).build();
        when(userRepository.findAll(any())).thenReturn(List.of(enc, enc));
        assertThrows(org.egov.user.domain.exception.DuplicateUserNameException.class,
                () -> userService.getUniqueUser("u", "pb", UserType.EMPLOYEE, ri()));

        when(userRepository.findAll(any())).thenReturn(List.of(enc));
        when(encryptionDecryptionUtil.decryptObject(any(), anyString(), eq(User.class), any()))
                .thenThrow(new RuntimeException("decrypt"));
        assertSame(enc, userService.getUniqueUser("u", "pb", UserType.EMPLOYEE, ri()));
    }

    @Test
    void decryptUserWithContext_mapsAuthRoles() {
        User encrypted = User.builder().uuid("1").build();
        org.egov.user.web.contract.auth.User auth = org.egov.user.web.contract.auth.User.builder()
                .uuid("1").id(1L).type("EMPLOYEE").tenantId("pb")
                .roles(Set.of(new org.egov.user.web.contract.auth.Role("Admin", "ADMIN", "pb"))).build();
        when(encryptionDecryptionUtil.decryptObject(anyList(), eq("User"), eq(User.class), any()))
                .thenReturn(List.of(User.builder().username("d").build()));
        assertEquals("d", userService.decryptUserWithContext(encrypted, auth).getUsername());
    }

    @Test
    void validateAndEnrichCitizen_otpUsernameNonNumericFails() {
        ReflectionTestUtils.setField(userService, "isCitizenLoginOtpBased", true);
        User user = User.builder().username("not-a-number").password(VALID_PASSWORD).tenantId("pb")
                .type(UserType.CITIZEN).name("n").active(true).roles(Set.of(Role.builder().code("C").build())).build();
        assertThrows(UserNameNotValidException.class, () -> userService.createCitizen(user, ri()));
    }

    @Test
    void validateUserRoles_emptySetThrows() {
        assertThrows(AtleastOneRoleCodeException.class,
                () -> ReflectionTestUtils.invokeMethod(userService, "validateUserRoles",
                        User.builder().roles(Set.of()).build()));
    }

    @Test
    void validateAndEnrichCitizen_otpAndDigilockerBothSetUsesOtpPath() {
        ReflectionTestUtils.setField(userService, "isCitizenLoginOtpBased", true);
        User user = User.builder().username("9876543210").type(UserType.CITIZEN).digilockerRegistration(true).build();
        ReflectionTestUtils.invokeMethod(userService, "validateAndEnrichCitizen", user);
        assertEquals("9876543210", user.getMobileNumber());
    }

    @Test
    void validateAndEnrichCitizen_digilockerNonOtpPath() {
        ReflectionTestUtils.setField(userService, "isCitizenLoginOtpBased", false);
        User digiOnly = User.builder().username("999").type(UserType.CITIZEN).digilockerRegistration(true).build();
        ReflectionTestUtils.invokeMethod(userService, "validateAndEnrichCitizen", digiOnly);
        assertEquals("999", digiOnly.getMobileNumber());
        User nonDigi = User.builder().username("999").type(UserType.CITIZEN).digilockerRegistration(false).build();
        ReflectionTestUtils.invokeMethod(userService, "validateAndEnrichCitizen", nonDigi);
        assertNull(nonDigi.getMobileNumber());
    }

    @Test
    void validateAndEnrichCitizen_digilockerCreateCitizen() {
        ReflectionTestUtils.setField(userService, "isCitizenLoginOtpBased", false);
        User digi = User.builder().username("9876543210").password(VALID_PASSWORD).tenantId("pb.city")
                .type(UserType.CITIZEN).digilockerRegistration(true).name("n").active(true)
                .roles(Set.of(Role.builder().code("C").build())).build();
        when(userRepository.isUserPresent(anyString(), anyString(), any())).thenReturn(false);
        when(userRepository.create(any())).thenAnswer(i -> i.getArgument(0));
        userService.createCitizen(digi, ri());
        assertEquals("9876543210", digi.getMobileNumber());
    }

    @Test
    void conditionallyValidateOtp_skipsWhenNotMandatory() {
        User user = User.builder().username("9999888877").name("N").mobileNumber("9999888877").active(true)
                .type(UserType.CITIZEN).tenantId("pb").roles(Set.of(Role.builder().code("C").build()))
                .password(VALID_PASSWORD).otpValidationMandatory(false).build();
        user.setMobileValidationMandatory(true);
        when(userRepository.isUserPresent(anyString(), anyString(), any())).thenReturn(false);
        when(userRepository.create(any())).thenAnswer(i -> i.getArgument(0));
        userService.createUser(user, ri());
        verify(otpRepository, never()).validateOtp(any());
    }

    @Test
    void validateUserRoles_nullRolesThrows() {
        assertThrows(AtleastOneRoleCodeException.class,
                () -> ReflectionTestUtils.invokeMethod(userService, "validateUserRoles",
                        User.builder().roles(null).build()));
    }

    @Test
    void partialUpdate_emailBranchOnlyNewEmail() {
        User existing = User.builder().id(1L).uuid("u").emailId(null).loggedInUserId(1L).loggedInUserUuid("u")
                .username("user").tenantId("t").type(UserType.CITIZEN).password(VALID_PASSWORD)
                .roles(Set.of(Role.builder().code("C").build())).build();
        User updated = existing.toBuilder().emailId("new@e.com").build();
        when(userRepository.findAll(any())).thenReturn(List.of(existing), List.of(updated));
        userService.partialUpdate(updated, ri());
        verify(notificationUtil, never()).sendEmail(any(), any(), any());
    }

    @Test
    void setFileStoreUrls_nullPhotoAndEmptyMap() throws Exception {
        User noPhoto = User.builder().uuid("u").tenantId("pb").photo(null).build();
        User withPhoto = User.builder().uuid("u2").tenantId("pb").photo("fs").build();
        when(userRepository.findAll(any())).thenReturn(List.of(noPhoto, withPhoto));
        when(fileRepository.getUrlByFileStoreId(eq("pb"), anyList())).thenReturn(Map.of());
        userService.searchUsers(UserSearchCriteria.builder().tenantId("pb").userName("u").build(), true, ri());
    }

    @Test
    void createAddress_invalidUuidAndCorrespondenceDuplicate() {
        when(userRepository.getUserIdByUuid("bad")).thenReturn(null);
        assertThrows(IllegalArgumentException.class,
                () -> userService.createAddress("bad", Address.builder().type(AddressType.PERMANENT).build()));
        when(userRepository.getUserIdByUuid("uuid")).thenReturn(1L);
        when(addressRepository.getAddressV2(any())).thenReturn(List.of(Address.builder().id(1L).build()));
        Address corr = Address.builder().type(AddressType.CORRESPONDENCE).tenantId("pb")
                .address("a").city("c").pinCode("1").build();
        assertThrows(IllegalArgumentException.class, () -> userService.createAddress("uuid", corr));
    }

    @Test
    void resetFailedLoginAttempts_contractUser() {
        userService.resetFailedLoginAttempts(
                org.egov.user.web.contract.auth.User.builder().uuid("u").build());
        verify(userRepository).resetFailedLoginAttemptsForUser("u");
    }

    @Test
    void updateWithoutOtpValidation_unlockResetsAttempts() {
        User existing = User.builder().id(1L).uuid("u").tenantId("pb.city").type(UserType.CITIZEN).accountLocked(true)
                .username("u").password(VALID_PASSWORD).roles(Set.of(Role.builder().code("C").build())).build();
        User unlock = existing.toBuilder().accountLocked(false).password(VALID_PASSWORD).build();
        when(userRepository.findAll(any())).thenReturn(List.of(existing), List.of(unlock));
        userService.updateWithoutOtpValidation(unlock, ri());
        verify(userRepository).resetFailedLoginAttemptsForUser("u");
    }

    @Test
    void updatePasswordNonLoggedIn_employeeOtpDisabledPath() {
        ReflectionTestUtils.setField(userService, "isEmployeeLoginOtpBased", true);
        User employee = User.builder().id(1L).uuid("u").username("u").tenantId("pb").type(UserType.EMPLOYEE)
                .password(VALID_PASSWORD).roles(Set.of(Role.builder().code("E").build())).build();
        when(userRepository.findAll(any())).thenReturn(List.of(employee));
        when(encryptionDecryptionUtil.decryptObject(any(), any(), any(), any())).thenReturn(employee);
        when(otpRepository.validateOtp(any())).thenReturn(true);
        assertThrows(InvalidUpdatePasswordRequestException.class, () -> userService.updatePasswordForNonLoggedInUser(
                NonLoggedInUserUpdatePasswordRequest.builder().userName("u").tenantId("pb").type(UserType.EMPLOYEE)
                        .otpReference("o").newPassword(VALID_PASSWORD).build(), ri()));
    }

    @Test
    void createAddress_passesMandatoryValidation() {
        ReflectionTestUtils.setField(userService, "addressMandatoryFieldsEnabled", true);
        when(userRepository.getUserIdByUuid("uuid")).thenReturn(2L);
        when(addressRepository.getAddressV2(any())).thenReturn(List.of());
        when(addressRepository.createAddressV2(any(), anyLong(), anyString()))
                .thenReturn(Address.builder().id(1L).build());
        Address ok = Address.builder().type(AddressType.PERMANENT).address("a").city("c").pinCode("1").tenantId("pb").build();
        assertNotNull(userService.createAddress("uuid", ok));
    }

    @Test
    void updateUserV2_noUnlockWhenAccountLockedNull() {
        User existing = User.builder().uuid("u").tenantId("pb").type(UserType.CITIZEN).accountLocked(true)
                .username("u").password(VALID_PASSWORD).roles(Set.of(Role.builder().code("C").build())).build();
        User update = existing.toBuilder().accountLocked(null).build();
        when(userRepository.findAll(any())).thenReturn(List.of(existing), List.of(update));
        userService.updateUserV2(update, ri());
        verify(userRepository, never()).resetFailedLoginAttemptsForUser(anyString());
    }

    @Test
    void validateAndEnrichCitizen_otpNumericSetsMobile() {
        ReflectionTestUtils.setField(userService, "isCitizenLoginOtpBased", true);
        User user = User.builder().username("9876543210").password(VALID_PASSWORD).tenantId("pb")
                .type(UserType.CITIZEN).name("n").active(true).roles(Set.of(Role.builder().code("C").build())).build();
        when(userRepository.isUserPresent(anyString(), anyString(), any())).thenReturn(false);
        when(userRepository.create(any())).thenAnswer(i -> i.getArgument(0));
        userService.createCitizen(user, ri());
        assertEquals("9876543210", user.getMobileNumber());
    }

    @Test
    void validateUserRoles_withRolesPasses() {
        assertDoesNotThrow(() -> ReflectionTestUtils.invokeMethod(userService, "validateUserRoles",
                User.builder().roles(Set.of(Role.builder().code("C").build())).build()));
    }

    @Test
    void updateWithoutOtpValidation_noResetWhenAlreadyUnlocked() {
        User existing = User.builder().uuid("u").tenantId("pb").type(UserType.CITIZEN).accountLocked(false)
                .username("u").password(VALID_PASSWORD).roles(Set.of(Role.builder().code("C").build())).build();
        User update = existing.toBuilder().accountLocked(false).password(VALID_PASSWORD).build();
        when(userRepository.findAll(any())).thenReturn(List.of(existing), List.of(update));
        userService.updateWithoutOtpValidation(update, ri());
        verify(userRepository, never()).resetFailedLoginAttemptsForUser(anyString());
    }

    @Test
    void updateUserV2_noResetWhenStillLockedOrAlreadyUnlocked() {
        User locked = User.builder().uuid("u").tenantId("pb").type(UserType.CITIZEN).accountLocked(true)
                .username("u").password(VALID_PASSWORD).roles(Set.of(Role.builder().code("C").build())).build();
        when(userRepository.findAll(any())).thenReturn(List.of(locked), List.of(locked.toBuilder().accountLocked(true).build()));
        userService.updateUserV2(locked.toBuilder().accountLocked(true).password(VALID_PASSWORD).build(), ri());
        User unlocked = locked.toBuilder().accountLocked(false).build();
        User wasOpen = User.builder().uuid("u2").tenantId("pb").type(UserType.CITIZEN).accountLocked(false)
                .username("u2").password(VALID_PASSWORD).roles(Set.of(Role.builder().code("C").build())).build();
        when(userRepository.findAll(any())).thenReturn(List.of(wasOpen), List.of(wasOpen.toBuilder().accountLocked(false).build()));
        userService.updateUserV2(wasOpen.toBuilder().accountLocked(false).password(VALID_PASSWORD).build(), ri());
        verify(userRepository, never()).resetFailedLoginAttemptsForUser("u2");
    }

    @Test
    void updateWithoutOtp_noResetWhenExistingNotLocked() {
        User existing = User.builder().id(1L).uuid("u").tenantId("pb").type(UserType.CITIZEN).accountLocked(false)
                .username("u").password(VALID_PASSWORD).roles(Set.of(Role.builder().code("C").build())).build();
        User update = existing.toBuilder().accountLocked(false).password(VALID_PASSWORD).build();
        when(userRepository.findAll(any())).thenReturn(List.of(existing), List.of(update));
        userService.updateWithoutOtpValidation(update, ri());
        verify(userRepository, never()).resetFailedLoginAttemptsForUser(anyString());
    }

    @Test
    void updateWithoutOtp_unlockBranchFalseWhenStillLocked() {
        User locked = User.builder().uuid("u").tenantId("pb").type(UserType.CITIZEN).accountLocked(true)
                .username("u").password(VALID_PASSWORD).roles(Set.of(Role.builder().code("C").build())).build();
        User stillLocked = locked.toBuilder().accountLocked(true).password(VALID_PASSWORD).build();
        when(userRepository.findAll(any())).thenReturn(List.of(locked), List.of(stillLocked));
        userService.updateWithoutOtpValidation(stillLocked, ri());
        verify(userRepository, never()).resetFailedLoginAttemptsForUser(anyString());
    }

    @Test
    void updateWithoutOtp_userStaysLockedNoReset() {
        User locked = User.builder().uuid("u").tenantId("pb").type(UserType.CITIZEN).accountLocked(true)
                .username("u").password(VALID_PASSWORD).roles(Set.of(Role.builder().code("C").build())).build();
        when(userRepository.findAll(any())).thenReturn(List.of(locked), List.of(locked));
        userService.updateWithoutOtpValidation(locked, ri());
        verify(userRepository, never()).resetFailedLoginAttemptsForUser(anyString());
    }

    @Test
    void updatePassword_loggedInCitizenWhenOtpDisabledSucceeds() {
        ReflectionTestUtils.setField(userService, "isCitizenLoginOtpBased", false);
        User citizen = User.builder().id(1L).uuid("u").username("u").tenantId("pb").type(UserType.CITIZEN)
                .password(VALID_PASSWORD).roles(Set.of(Role.builder().code("C").build())).build();
        when(userRepository.findAll(any())).thenReturn(List.of(citizen));
        userService.updatePasswordForLoggedInUser(LoggedInUserUpdatePasswordRequest.builder()
                .userName("u").tenantId("pb").type(UserType.CITIZEN)
                .existingPassword(VALID_PASSWORD).newPassword(VALID_PASSWORD).build());
    }

    @Test
    void updatePassword_loggedInEmployeeWhenOtpDisabledSucceeds() {
        ReflectionTestUtils.setField(userService, "isEmployeeLoginOtpBased", false);
        User employee = User.builder().id(1L).uuid("e").username("e").tenantId("pb").type(UserType.EMPLOYEE)
                .password(VALID_PASSWORD).roles(Set.of(Role.builder().code("E").build())).build();
        when(userRepository.findAll(any())).thenReturn(List.of(employee));
        userService.updatePasswordForLoggedInUser(LoggedInUserUpdatePasswordRequest.builder()
                .userName("e").tenantId("pb").type(UserType.EMPLOYEE)
                .existingPassword(VALID_PASSWORD).newPassword(VALID_PASSWORD).build());
        verify(userRepository).update(eq(employee), eq(employee), eq(1L), eq("e"));
    }

    @Test
    void updatePassword_loggedInEmployeeOtpDisabledThrows() {
        ReflectionTestUtils.setField(userService, "isEmployeeLoginOtpBased", true);
        User employee = User.builder().id(1L).uuid("e").username("e").tenantId("pb").type(UserType.EMPLOYEE)
                .password(VALID_PASSWORD).roles(Set.of(Role.builder().code("E").build())).build();
        when(userRepository.findAll(any())).thenReturn(List.of(employee));
        assertThrows(InvalidUpdatePasswordRequestException.class, () -> userService.updatePasswordForLoggedInUser(
                LoggedInUserUpdatePasswordRequest.builder().userName("e").tenantId("pb").type(UserType.EMPLOYEE)
                        .existingPassword(VALID_PASSWORD).newPassword(VALID_PASSWORD).build()));
    }

    @Test
    void updateWithoutOtp_staysLockedSkipsReset() {
        User locked = User.builder().uuid("u").tenantId("pb").type(UserType.CITIZEN).accountLocked(true)
                .username("u").password(VALID_PASSWORD).roles(Set.of(Role.builder().code("C").build())).build();
        when(userRepository.findAll(any())).thenReturn(List.of(locked), List.of(locked.toBuilder().accountLocked(true).build()));
        userService.updateWithoutOtpValidation(locked.toBuilder().accountLocked(true).password(VALID_PASSWORD).build(), ri());
        verify(userRepository, never()).resetFailedLoginAttemptsForUser(anyString());
    }

    @Test
    void updatePassword_successWhenOtpFlagsOff() {
        User citizen = User.builder().id(1L).uuid("u").username("u").tenantId("pb").type(UserType.CITIZEN)
                .password(VALID_PASSWORD).roles(Set.of(Role.builder().code("C").build())).build();
        when(userRepository.findAll(any())).thenReturn(List.of(citizen));
        userService.updatePasswordForLoggedInUser(LoggedInUserUpdatePasswordRequest.builder()
                .userName("u").tenantId("pb").type(UserType.CITIZEN)
                .existingPassword(VALID_PASSWORD).newPassword(VALID_PASSWORD).build());
        when(encryptionDecryptionUtil.decryptObject(any(), any(), any(), any())).thenReturn(citizen);
        when(otpRepository.validateOtp(any())).thenReturn(true);
        userService.updatePasswordForNonLoggedInUser(NonLoggedInUserUpdatePasswordRequest.builder()
                .userName("u").tenantId("pb").type(UserType.CITIZEN).otpReference("o").newPassword(VALID_PASSWORD).build(), ri());
        User employee = User.builder().id(2L).uuid("e").username("e").tenantId("pb").type(UserType.EMPLOYEE)
                .password(VALID_PASSWORD).roles(Set.of(Role.builder().code("E").build())).build();
        when(userRepository.findAll(any())).thenReturn(List.of(employee));
        when(encryptionDecryptionUtil.decryptObject(any(), any(), any(), any())).thenReturn(employee);
        when(otpRepository.validateOtp(any())).thenReturn(true);
        ReflectionTestUtils.setField(userService, "isEmployeeLoginOtpBased", false);
        userService.updatePasswordForNonLoggedInUser(NonLoggedInUserUpdatePasswordRequest.builder()
                .userName("e").tenantId("pb").type(UserType.EMPLOYEE).otpReference("o").newPassword(VALID_PASSWORD).build(), ri());
    }
}