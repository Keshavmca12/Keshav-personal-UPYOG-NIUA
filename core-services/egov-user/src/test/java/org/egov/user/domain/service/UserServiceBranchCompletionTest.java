package org.egov.user.domain.service;

import org.egov.common.contract.request.RequestInfo;
import org.egov.tracer.model.CustomException;
import org.egov.user.domain.exception.AtleastOneRoleCodeException;
import org.egov.user.domain.exception.InvalidUpdatePasswordRequestException;
import org.egov.user.domain.model.Address;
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
class UserServiceBranchCompletionTest {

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

    private RequestInfo ri() {
        return RequestInfo.builder().userInfo(org.egov.common.contract.request.User.builder()
                .id(1L).uuid("uuid-1").build()).build();
    }

    @Test
    void searchUsersV2_setsFileStoreUrls_successAndFailure() throws Exception {
        User withPhoto = User.builder().uuid("u").tenantId("pb.amritsar").photo("fs-id").build();
        when(userRepository.findAllV2(any())).thenReturn(List.of(withPhoto));
        when(fileRepository.getUrlByFileStoreId(eq("pb.amritsar"), anyList()))
                .thenReturn(Map.of("fs-id", "http://cdn/photo"));
        userService.searchUsersV2(UserSearchCriteria.builder().tenantId("pb.amritsar").userName("u").build(), true, ri());
        assertEquals("http://cdn/photo", withPhoto.getPhoto());

        when(fileRepository.getUrlByFileStoreId(anyString(), anyList())).thenThrow(new RuntimeException("fs"));
        userService.searchUsersV2(UserSearchCriteria.builder().tenantId("pb.amritsar").userName("u").build(), true, ri());
    }

    @Test
    void validatePassword_lengthAndPatternBranches() {
        assertDoesNotThrow(() -> userService.validatePassword(null));
        assertThrows(CustomException.class, () -> userService.validatePassword("short"));
        assertThrows(CustomException.class, () -> userService.validatePassword("NoSpecial1"));
    }

    @Test
    void createCitizen_digilockerAndStateTenantBranches() {
        ReflectionTestUtils.setField(userService, "isCitizenLoginOtpBased", false);
        User digi = User.builder().username("9876543210").password(VALID_PASSWORD).tenantId("pb.amritsar")
                .type(UserType.CITIZEN).digilockerRegistration(true).name("n").active(true).otpReference("o")
                .roles(Set.of(Role.builder().code("C").build())).build();
        digi.setMobileValidationMandatory(true);
        when(userRepository.isUserPresent(anyString(), eq("pb"), eq(UserType.CITIZEN))).thenReturn(false);
        when(userRepository.create(any())).thenAnswer(i -> i.getArgument(0));
        assertNotNull(userService.createCitizen(digi, ri()));
    }

    @Test
    void updatePassword_loggedInSuccess_whenOtpDisabled() {
        ReflectionTestUtils.setField(userService, "isCitizenLoginOtpBased", false);
        ReflectionTestUtils.setField(userService, "isEmployeeLoginOtpBased", false);
        User user = User.builder().id(1L).uuid("u").username("u").tenantId("t").type(UserType.CITIZEN)
                .password("old").build();
        when(userRepository.findAll(any())).thenReturn(List.of(user));
        var req = org.egov.user.domain.model.LoggedInUserUpdatePasswordRequest.builder()
                .userName("u").tenantId("t").type(UserType.CITIZEN).existingPassword("old").newPassword(VALID_PASSWORD).build();
        userService.updatePasswordForLoggedInUser(req);
        verify(userRepository).update(eq(user), eq(user), eq(1L), eq("u"));
    }

    @Test
    void nonLoggedInPassword_successPath() {
        ReflectionTestUtils.setField(userService, "isCitizenLoginOtpBased", false);
        User user = User.builder().id(1L).uuid("u").username("u").tenantId("t").type(UserType.CITIZEN)
                .mobileNumber("9").password("old").build();
        when(userRepository.findAll(any())).thenReturn(List.of(user));
        when(otpRepository.validateOtp(any())).thenReturn(true);
        var req = org.egov.user.domain.model.NonLoggedInUserUpdatePasswordRequest.builder()
                .userName("u").tenantId("t").type(UserType.CITIZEN).otpReference("o").newPassword(VALID_PASSWORD).build();
        userService.updatePasswordForNonLoggedInUser(req, ri());
        verify(userRepository).update(any(), any(), eq(1L), eq("uuid-1"));
    }

    @Test
    void createAddress_otherTypeAndInvalidUuid() {
        when(userRepository.getUserIdByUuid("bad")).thenReturn(null);
        assertThrows(IllegalArgumentException.class, () -> userService.createAddress("bad",
                Address.builder().type(AddressType.OTHER).build()));

        when(userRepository.getUserIdByUuid("ok")).thenReturn(2L);
        when(addressRepository.getAddressV2(any())).thenReturn(List.of());
        Address saved = Address.builder().id(9L).type(AddressType.OTHER).tenantId("pb").build();
        when(addressRepository.createAddressV2(any(), eq(2L), anyString())).thenReturn(saved);
        Address out = userService.createAddress("ok",
                Address.builder().type(AddressType.OTHER).tenantId("pb").address("a").city("c").pinCode("1").build());
        assertEquals(9L, out.getId());
    }

    @Test
    void validateUserRoles_andUpdateUserV2_unlock() {
        User existing = User.builder().uuid("u").tenantId("pb.city").type(UserType.CITIZEN).username("u")
                .password(VALID_PASSWORD).accountLocked(true)
                .roles(Set.of(Role.builder().code("C").build())).build();
        when(userRepository.findAll(any())).thenReturn(List.of(existing), List.of(existing));
        User unlock = existing.toBuilder().accountLocked(false).password(VALID_PASSWORD).build();
        userService.updateUserV2(unlock, ri());
        verify(userRepository).resetFailedLoginAttemptsForUser("u");

        assertThrows(AtleastOneRoleCodeException.class, () -> ReflectionTestUtils.invokeMethod(
                userService, "validateUserRoles", User.builder().roles(null).build()));
    }

    @Test
    void conditionallyValidateOtp_skipsWhenNotMandatory() {
        User u = User.builder().username("999").name("n").mobileNumber("999").active(true)
                .type(UserType.CITIZEN).tenantId("t").roles(Set.of(Role.builder().code("C").build())).build();
        u.setOtpValidationMandatory(false);
        u.setMobileValidationMandatory(false);
        ReflectionTestUtils.invokeMethod(userService, "conditionallyValidateOtp", u);
        verify(otpRepository, never()).validateOtp(any());
    }
}