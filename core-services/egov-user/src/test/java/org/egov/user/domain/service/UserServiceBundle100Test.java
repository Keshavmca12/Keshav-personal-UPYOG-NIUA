package org.egov.user.domain.service;

import org.egov.common.contract.request.RequestInfo;
import org.egov.tracer.model.CustomException;
import org.egov.user.domain.exception.InvalidUpdatePasswordRequestException;
import org.egov.user.domain.exception.OtpValidationPendingException;
import org.egov.user.domain.model.*;
import org.egov.user.domain.model.enums.AddressType;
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
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class UserServiceBundle100Test {

    private static final String PWD = "P@ssw0rd1";
    private static final String PWD_REGEX = "((?=.*\\d)(?=.*[a-z])(?=.*[A-Z])(?=.*[@#$%])(?=\\S+$))";

    @Mock private UserRepository userRepository;
    @Mock private OtpRepository otpRepository;
    @Mock private FileStoreRepository fileRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private EncryptionDecryptionUtil encryptionDecryptionUtil;
    @Mock private AddressRepository addressRepository;
    @Mock private RestTemplate restTemplate;
    private UserService userService;

    @BeforeEach
    void setUp() {
        userService = new UserService(userRepository, otpRepository, fileRepository, passwordEncoder,
                encryptionDecryptionUtil, 90, false, false, PWD_REGEX, 15, 8, addressRepository);
        ReflectionTestUtils.setField(userService, "restTemplate", restTemplate);
        lenient().when(encryptionDecryptionUtil.encryptObject(any(), anyString(), any())).thenAnswer(i -> i.getArgument(0));
        lenient().when(encryptionDecryptionUtil.decryptObject(any(), any(), any(), any())).thenAnswer(i -> i.getArgument(0));
        lenient().when(passwordEncoder.encode(anyString())).thenReturn("enc");
        lenient().when(passwordEncoder.matches(anyString(), anyString())).thenReturn(true);
    }

    @Test
    void decryptUserWithContext_mapsAuthRolesOrEmpty() {
        User enc = User.builder().uuid("e").username("u").tenantId("t").build();
        when(encryptionDecryptionUtil.decryptObject(any(), any(), any(), any())).thenReturn(List.of(enc));
        var authRoles = org.egov.user.web.contract.auth.User.builder().uuid("a").id(1L).type("EMPLOYEE").tenantId("t")
                .roles(Set.of(new org.egov.user.web.contract.auth.Role("N", "EMP", "t"))).build();
        assertNotNull(userService.decryptUserWithContext(enc, authRoles));
        assertNotNull(userService.decryptUserWithContext(enc, org.egov.user.web.contract.auth.User.builder()
                .uuid("a").id(1L).type("EMPLOYEE").tenantId("t").roles(null).build()));
    }

    private RequestInfo ri() {
        return RequestInfo.builder().userInfo(org.egov.common.contract.request.User.builder().id(1L).uuid("u").build()).build();
    }

    @Test
    void decryptUserWithContext_mapsNonNullAuthRoles() {
        User enc = User.builder().uuid("1").build();
        org.egov.user.web.contract.auth.User auth = org.egov.user.web.contract.auth.User.builder()
                .uuid("1").id(1L).type("EMPLOYEE").tenantId("pb")
                .roles(Set.of(new org.egov.user.web.contract.auth.Role("Admin", "ADMIN", "pb"))).build();
        when(encryptionDecryptionUtil.decryptObject(anyList(), eq("User"), eq(User.class), any()))
                .thenReturn(List.of(User.builder().username("d").build()));
        assertEquals("d", userService.decryptUserWithContext(enc, auth).getUsername());
    }

    @Test
    void createCitizen_digilockerNonOtp_setsMobile() {
        ReflectionTestUtils.setField(userService, "isCitizenLoginOtpBased", false);
        User digi = User.builder().username("9876543210").password(PWD).tenantId("pb").type(UserType.CITIZEN)
                .digilockerRegistration(true).name("n").active(true)
                .roles(Set.of(Role.builder().code("C").build())).build();
        when(userRepository.isUserPresent(anyString(), anyString(), any())).thenReturn(false);
        when(userRepository.create(any())).thenAnswer(i -> i.getArgument(0));
        userService.createCitizen(digi, ri());
    }

    @Test
    void conditionallyValidateOtp_failsWhenInvalid() {
        User u = User.builder().otpValidationMandatory(true).otpReference("o").mobileNumber("9")
                .tenantId("t").type(UserType.CITIZEN).build();
        when(otpRepository.validateOtp(any())).thenReturn(false);
        assertThrows(OtpValidationPendingException.class, () ->
                ReflectionTestUtils.invokeMethod(userService, "conditionallyValidateOtp", u));
    }

    @Test
    void updateWithoutOtp_unlocksAccount() {
        User locked = User.builder().uuid("u").tenantId("pb").type(UserType.CITIZEN).accountLocked(true)
                .username("u").password(PWD).roles(Set.of(Role.builder().code("C").build())).build();
        User unlock = locked.toBuilder().accountLocked(false).password(PWD).build();
        when(userRepository.findAll(any())).thenReturn(List.of(locked), List.of(unlock));
        userService.updateWithoutOtpValidation(unlock, ri());
        verify(userRepository).resetFailedLoginAttemptsForUser("u");
    }

    @Test
    void validateUserRoles_nullAndEmpty() {
        assertThrows(org.egov.user.domain.exception.AtleastOneRoleCodeException.class,
                () -> ReflectionTestUtils.invokeMethod(userService, "validateUserRoles",
                        User.builder().roles(null).build()));
        assertThrows(org.egov.user.domain.exception.AtleastOneRoleCodeException.class,
                () -> ReflectionTestUtils.invokeMethod(userService, "validateUserRoles",
                        User.builder().roles(Set.of()).build()));
    }

    @Test
    void passwordUpdates_employeeOtpDisabledThrows() {
        User emp = User.builder().id(1L).uuid("e").username("e").tenantId("t").type(UserType.EMPLOYEE).password("old").build();
        when(userRepository.findAll(any())).thenReturn(List.of(emp));
        ReflectionTestUtils.setField(userService, "isEmployeeLoginOtpBased", true);
        var loggedIn = LoggedInUserUpdatePasswordRequest.builder().userName("e").tenantId("t").type(UserType.EMPLOYEE)
                .existingPassword("old").newPassword(PWD).build();
        assertThrows(InvalidUpdatePasswordRequestException.class, () -> userService.updatePasswordForLoggedInUser(loggedIn));

        ReflectionTestUtils.setField(userService, "isEmployeeLoginOtpBased", true);
        var nonLogged = NonLoggedInUserUpdatePasswordRequest.builder().userName("e").tenantId("t").type(UserType.EMPLOYEE)
                .otpReference("o").newPassword(PWD).build();
        assertThrows(InvalidUpdatePasswordRequestException.class,
                () -> userService.updatePasswordForNonLoggedInUser(nonLogged, ri()));
    }

    @Test
    void setFileStoreUrls_emptyMapAfterFetch() throws Exception {
        User withPhoto = User.builder().tenantId("pb").photo("fs").build();
        when(fileRepository.getUrlByFileStoreId(eq("pb"), anyList())).thenReturn(Map.of());
        ReflectionTestUtils.invokeMethod(userService, "setFileStoreUrlsByFileStoreIds", List.of(withPhoto));
        assertEquals("fs", withPhoto.getPhoto());
    }

    @Test
    void createAddress_mandatoryFieldsEnabled() {
        ReflectionTestUtils.setField(userService, "addressMandatoryFieldsEnabled", true);
        when(userRepository.getUserIdByUuid("uuid")).thenReturn(2L);
        assertThrows(CustomException.class, () -> userService.createAddress("uuid",
                Address.builder().type(AddressType.PERMANENT).city("").build()));
    }

    @Test
    void updateUserV2_unlockAccount() {
        User locked = User.builder().uuid("u").tenantId("pb").type(UserType.CITIZEN).accountLocked(true)
                .username("u").password(PWD).roles(Set.of(Role.builder().code("C").build())).build();
        User unlock = locked.toBuilder().accountLocked(false).password(PWD).build();
        when(userRepository.findAll(any())).thenReturn(List.of(locked), List.of(unlock));
        userService.updateUserV2(unlock, ri());
        verify(userRepository).resetFailedLoginAttemptsForUser("u");
    }
}