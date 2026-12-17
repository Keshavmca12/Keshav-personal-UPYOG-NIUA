package org.egov.user.domain.service;

import org.egov.common.contract.request.RequestInfo;
import org.egov.user.domain.exception.InvalidUpdatePasswordRequestException;
import org.egov.user.domain.model.*;
import org.egov.user.domain.model.enums.UserType;
import org.egov.user.domain.service.utils.EncryptionDecryptionUtil;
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
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class UserServiceZeroBranchTest {

    private static final String PWD = "P@ssw0rd1";
    private static final String PWD_REGEX = "((?=.*\\d)(?=.*[a-z])(?=.*[A-Z])(?=.*[@#$%])(?=\\S+$))";

    @Mock private UserRepository userRepository;
    @Mock private OtpRepository otpRepository;
    @Mock private FileStoreRepository fileRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private EncryptionDecryptionUtil encryptionDecryptionUtil;
    @Mock private AddressRepository addressRepository;
    private UserService userService;

    @BeforeEach
    void setUp() {
        userService = new UserService(userRepository, otpRepository, fileRepository, passwordEncoder,
                encryptionDecryptionUtil, 90, false, false, PWD_REGEX, 15, 8, addressRepository);
        ReflectionTestUtils.setField(userService, "restTemplate", mock(RestTemplate.class));
        lenient().when(encryptionDecryptionUtil.encryptObject(any(), anyString(), any())).thenAnswer(i -> i.getArgument(0));
        lenient().when(encryptionDecryptionUtil.decryptObject(any(), any(), any(), any())).thenAnswer(i -> i.getArgument(0));
        lenient().when(passwordEncoder.encode(anyString())).thenReturn("enc");
        lenient().when(passwordEncoder.matches(anyString(), anyString())).thenReturn(true);
    }

    private RequestInfo ri() {
        return RequestInfo.builder().userInfo(org.egov.common.contract.request.User.builder().id(1L).uuid("u").build()).build();
    }

    @Test
    void decryptUserWithContext_roleMappingStream() {
        User enc = User.builder().uuid("1").build();
        org.egov.user.web.contract.auth.User auth = org.egov.user.web.contract.auth.User.builder()
                .uuid("1").id(1L).type("EMPLOYEE").tenantId("pb")
                .roles(Set.of(new org.egov.user.web.contract.auth.Role("N", "ADMIN", "pb"))).build();
        when(encryptionDecryptionUtil.decryptObject(anyList(), eq("User"), eq(User.class), any()))
                .thenReturn(List.of(User.builder().username("d").build()));
        assertNotNull(userService.decryptUserWithContext(enc, auth));
    }

    @Test
    void validateAndEnrichCitizen_digilockerBranch() {
        ReflectionTestUtils.setField(userService, "isCitizenLoginOtpBased", false);
        User digi = User.builder().username("9876543210").password(PWD).tenantId("pb").type(UserType.CITIZEN)
                .digilockerRegistration(true).name("n").active(true).roles(Set.of(Role.builder().code("C").build())).build();
        when(userRepository.isUserPresent(anyString(), anyString(), any())).thenReturn(false);
        when(userRepository.create(any())).thenAnswer(i -> i.getArgument(0));
        userService.createCitizen(digi, ri());
    }

    @Test
    void conditionallyValidateOtp_invalid() {
        User u = User.builder().otpValidationMandatory(true).otpReference("o").mobileNumber("9").tenantId("t").type(UserType.CITIZEN).build();
        when(otpRepository.validateOtp(any())).thenReturn(false);
        assertThrows(org.egov.user.domain.exception.OtpValidationPendingException.class,
                () -> ReflectionTestUtils.invokeMethod(userService, "conditionallyValidateOtp", u));
    }

    @Test
    void updateWithoutOtpValidation_unlockBranches() {
        User locked = User.builder().id(1L).uuid("u").tenantId("pb").type(UserType.CITIZEN).accountLocked(true)
                .username("u").password(PWD).roles(Set.of(Role.builder().code("C").build())).build();
        User unlock = locked.toBuilder().accountLocked(false).password(PWD).build();
        when(userRepository.findAll(any())).thenReturn(List.of(locked), List.of(unlock));
        userService.updateWithoutOtpValidation(unlock, ri());
        verify(userRepository).resetFailedLoginAttemptsForUser("u");
    }

    @Test
    void validateUserRoles_nullAndEmpty() {
        assertThrows(org.egov.user.domain.exception.AtleastOneRoleCodeException.class,
                () -> ReflectionTestUtils.invokeMethod(userService, "validateUserRoles", User.builder().roles(null).build()));
        assertThrows(org.egov.user.domain.exception.AtleastOneRoleCodeException.class,
                () -> ReflectionTestUtils.invokeMethod(userService, "validateUserRoles", User.builder().roles(Set.of()).build()));
    }

    @Test
    void passwordUpdate_otpDisabledCitizenAndEmployee() {
        ReflectionTestUtils.setField(userService, "isCitizenLoginOtpBased", false);
        ReflectionTestUtils.setField(userService, "isEmployeeLoginOtpBased", false);
        User citizen = User.builder().id(1L).uuid("c").username("c").tenantId("t").type(UserType.CITIZEN).password("old").build();
        when(userRepository.findAll(any())).thenReturn(List.of(citizen));
        var req = LoggedInUserUpdatePasswordRequest.builder().userName("c").tenantId("t").type(UserType.CITIZEN)
                .existingPassword("old").newPassword(PWD).build();
        userService.updatePasswordForLoggedInUser(req);

        ReflectionTestUtils.setField(userService, "isEmployeeLoginOtpBased", true);
        User emp = citizen.toBuilder().type(UserType.EMPLOYEE).build();
        when(userRepository.findAll(any())).thenReturn(List.of(emp));
        var empReq = LoggedInUserUpdatePasswordRequest.builder().userName("c").tenantId("t").type(UserType.EMPLOYEE)
                .existingPassword("old").newPassword(PWD).build();
        assertThrows(InvalidUpdatePasswordRequestException.class, () -> userService.updatePasswordForLoggedInUser(empReq));
    }

    @Test
    void nonLoggedInPassword_branches() {
        ReflectionTestUtils.setField(userService, "isCitizenLoginOtpBased", true);
        User u = User.builder().id(1L).uuid("c").username("c").tenantId("t").type(UserType.CITIZEN).build();
        when(userRepository.findAll(any())).thenReturn(List.of(u));
        var req = NonLoggedInUserUpdatePasswordRequest.builder().userName("c").tenantId("t").type(UserType.CITIZEN)
                .otpReference("o").newPassword(PWD).build();
        assertThrows(InvalidUpdatePasswordRequestException.class, () -> userService.updatePasswordForNonLoggedInUser(req, ri()));

        ReflectionTestUtils.setField(userService, "isCitizenLoginOtpBased", false);
        ReflectionTestUtils.setField(userService, "isEmployeeLoginOtpBased", true);
        User emp = u.toBuilder().type(UserType.EMPLOYEE).build();
        when(userRepository.findAll(any())).thenReturn(List.of(emp));
        var empReq = NonLoggedInUserUpdatePasswordRequest.builder().userName("c").tenantId("t").type(UserType.EMPLOYEE)
                .otpReference("o").newPassword(PWD).build();
        assertThrows(InvalidUpdatePasswordRequestException.class, () -> userService.updatePasswordForNonLoggedInUser(empReq, ri()));
    }

    @Test
    void validatePassword_patternFailure() {
        assertThrows(org.egov.tracer.model.CustomException.class, () -> userService.validatePassword("NoDigits!!"));
    }

    @Test
    void createAddress_mandatoryValidationBranch() {
        ReflectionTestUtils.setField(userService, "addressMandatoryFieldsEnabled", true);
        when(userRepository.getUserIdByUuid("u")).thenReturn(2L);
        assertThrows(org.egov.tracer.model.CustomException.class, () -> userService.createAddress("u",
                org.egov.user.domain.model.Address.builder().type(org.egov.user.domain.model.enums.AddressType.PERMANENT).build()));
    }

    @Test
    void resetFailedLogin_contractUserNullGuard() {
        userService.resetFailedLoginAttempts((org.egov.user.web.contract.auth.User) null);
        userService.resetFailedLoginAttempts(org.egov.user.web.contract.auth.User.builder().uuid(null).build());
        verify(userRepository, never()).resetFailedLoginAttemptsForUser(anyString());
    }

    @Test
    void updateUserV2_unlockBranch() {
        User locked = User.builder().uuid("u").tenantId("pb").type(UserType.CITIZEN).accountLocked(true)
                .username("u").password(PWD).roles(Set.of(Role.builder().code("C").build())).build();
        User unlock = locked.toBuilder().accountLocked(false).password(PWD).build();
        when(userRepository.findAll(any())).thenReturn(List.of(locked), List.of(unlock));
        userService.updateUserV2(unlock, ri());
        verify(userRepository).resetFailedLoginAttemptsForUser("u");
    }
}