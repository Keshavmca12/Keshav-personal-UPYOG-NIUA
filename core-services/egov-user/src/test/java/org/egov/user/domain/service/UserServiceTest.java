package org.egov.user.domain.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.util.*;
import java.util.concurrent.TimeUnit;

import org.egov.common.contract.request.RequestInfo;
import org.egov.tracer.model.CustomException;
import org.egov.user.domain.exception.*;
import org.egov.user.domain.model.*;
import org.egov.user.domain.model.enums.*;
import org.egov.user.domain.service.utils.*;
import org.egov.user.persistence.dto.FailedLoginAttempt;
import org.egov.user.persistence.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.*;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestTemplate;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class UserServiceTest {

    private static final String PWD_REGEX = "((?=.*\\d)(?=.*[a-z])(?=.*[A-Z])(?=.*[@#$%])(?=\\S+$))";
    private static final String VALID_PASSWORD = "P@ssw0rd";

    @Mock private UserRepository userRepository;
    @Mock private OtpRepository otpRepository;
    @Mock private FileStoreRepository fileRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private EncryptionDecryptionUtil encryptionDecryptionUtil;
    @Mock private AddressRepository addressRepository;
    @Mock private RestTemplate restTemplate;
    @Mock private NotificationUtil notificationUtil;
    private UserService userService;

    @BeforeEach
    void setUp() {
        userService = new UserService(userRepository, otpRepository, fileRepository, passwordEncoder,
                encryptionDecryptionUtil, 90, false, false, PWD_REGEX, 15, 8, addressRepository);
        ReflectionTestUtils.setField(userService, "restTemplate", restTemplate);
        ReflectionTestUtils.setField(userService, "notificationUtil", notificationUtil);
        ReflectionTestUtils.setField(userService, "userHost", "http://user-host");
        ReflectionTestUtils.setField(userService, "accountUnlockCoolDownPeriod", 30L);
        ReflectionTestUtils.setField(userService, "maxInvalidLoginAttemptsPeriod", 60L);
        ReflectionTestUtils.setField(userService, "maxInvalidLoginAttempts", 2L);
        ReflectionTestUtils.setField(userService, "createUserValidateName", true);
        ReflectionTestUtils.setField(userService, "addressMandatoryFieldsEnabled", false);
        lenient().when(encryptionDecryptionUtil.encryptObject(any(), anyString(), any())).thenAnswer(i -> i.getArgument(0));
        lenient().when(encryptionDecryptionUtil.decryptObject(any(), any(), any(), any())).thenAnswer(i -> i.getArgument(0));
        lenient().when(passwordEncoder.encode(anyString())).thenAnswer(i -> "enc-" + i.getArgument(0));
        lenient().when(passwordEncoder.matches(anyString(), anyString())).thenReturn(true);
    }

    @Test void getUniqueUser_invalid() { assertThrows(UserNotFoundException.class, () -> userService.getUniqueUser(null, "t", UserType.CITIZEN, ri())); }
    @Test void getUniqueUser_empty() { when(userRepository.findAll(any())).thenReturn(List.of()); assertThrows(UserNotFoundException.class, () -> userService.getUniqueUser("u", "t", UserType.CITIZEN, ri())); }
    @Test void getUniqueUser_dup() { User u = User.builder().build(); when(userRepository.findAll(any())).thenReturn(List.of(u, u)); assertThrows(DuplicateUserNameException.class, () -> userService.getUniqueUser("u", "pb.x", UserType.CITIZEN, ri())); }
    @Test void getUniqueUser_skipDecrypt() { User u = User.builder().username("e").build(); when(userRepository.findAll(any())).thenReturn(List.of(u)); assertSame(u, userService.getUniqueUser("u", "t", UserType.EMPLOYEE, RequestInfo.builder().build())); }
    @Test void getUniqueUser_decrypt() { User e = User.builder().username("e").build(); User d = User.builder().username("d").build(); when(userRepository.findAll(any())).thenReturn(List.of(e)); when(encryptionDecryptionUtil.decryptObject(e, "User", User.class, ri())).thenReturn(d); assertEquals("d", userService.getUniqueUser("u", "t", UserType.EMPLOYEE, ri()).getUsername()); }
    @Test void getUniqueUser_decryptFail() { User e = User.builder().username("e").build(); when(userRepository.findAll(any())).thenReturn(List.of(e)); when(encryptionDecryptionUtil.decryptObject(any(), eq("User"), eq(User.class), any())).thenThrow(new RuntimeException()); assertSame(e, userService.getUniqueUser("u", "t", UserType.EMPLOYEE, ri())); }
    @Test void decryptUserWithContext_null() { assertNull(userService.decryptUserWithContext(null, authUser())); }
    @Test void decryptUserWithContext_ok() { User e = User.builder().uuid("1").build(); User d = User.builder().uuid("1").username("d").build(); when(encryptionDecryptionUtil.decryptObject(anyList(), eq("User"), eq(User.class), any())).thenReturn(List.of(d)); assertEquals("d", userService.decryptUserWithContext(e, authUser()).getUsername()); }
    @Test void decryptUserWithContext_retry() { User e = User.builder().uuid("1").build(); User d = User.builder().username("d").build(); when(encryptionDecryptionUtil.decryptObject(anyList(), eq("User"), eq(User.class), any())).thenThrow(new RuntimeException()); when(encryptionDecryptionUtil.decryptObject(anyList(), isNull(), eq(User.class), any())).thenReturn(List.of(d)); assertEquals("d", userService.decryptUserWithContext(e, authUser()).getUsername()); }
    @Test void decryptUserWithContext_fail() { User e = User.builder().username("e").build(); when(encryptionDecryptionUtil.decryptObject(anyList(), any(), eq(User.class), any())).thenThrow(new RuntimeException()); assertSame(e, userService.decryptUserWithContext(e, authUserNullRoles())); }
    @Test void getUserByUuid_mobile() { User u = User.builder().uuid("u1").mobileNumber("9").build(); when(userRepository.findAll(any())).thenReturn(List.of(u)); assertEquals(u, userService.getUserByUuid("u1")); assertEquals(u, userService.getUserBymobileNumber("9")); }
    @Test void getUserByUuid_missing() { assertThrows(UserNotFoundException.class, () -> userService.getUserByUuid(null)); when(userRepository.findAll(any())).thenReturn(List.of()); assertThrows(UserNotFoundException.class, () -> userService.getUserByUuid("u1")); }
    @Test void getUserByMobile_missing() { assertThrows(UserNotFoundException.class, () -> userService.getUserBymobileNumber("")); when(userRepository.findAll(any())).thenReturn(List.of()); assertThrows(UserNotFoundException.class, () -> userService.getUserBymobileNumber("9")); }
    @Test void searchUsers_decryptNullList() {
        UserSearchCriteria c = UserSearchCriteria.builder().userName("u").tenantId("t").build();
        when(userRepository.findAll(any())).thenReturn(List.of(User.builder().build()));
        when(encryptionDecryptionUtil.decryptObject(anyList(), isNull(), eq(User.class), any())).thenReturn(null);
        assertNull(userService.searchUsers(c, true, ri()));
    }
    @Test void searchUsers_flow() { UserSearchCriteria c = UserSearchCriteria.builder().userName("u").tenantId("t").build(); List<User> list = List.of(User.builder().username("u").build()); when(userRepository.findAll(any())).thenReturn(list); assertEquals(1, userService.searchUsers(c, true, ri()).size()); }
    @Test void searchUsers_empty() { UserSearchCriteria c = UserSearchCriteria.builder().userName("u").tenantId("t").build(); when(userRepository.findAll(any())).thenReturn(List.of()); assertTrue(userService.searchUsers(c, false, ri()).isEmpty()); }
    @Test void searchUsers_decryptFail() { List<User> list = List.of(User.builder().build()); when(userRepository.findAll(any())).thenReturn(list); when(encryptionDecryptionUtil.decryptObject(any(), isNull(), eq(User.class), any())).thenThrow(new RuntimeException()); assertSame(list, userService.searchUsers(UserSearchCriteria.builder().userName("u").tenantId("t").build(), true, ri())); }
    @Test void createUser_ok() { User u = validUser(false); when(userRepository.isUserPresent(anyString(), anyString(), any())).thenReturn(false); User saved = User.builder().uuid(u.getUuid()).build(); when(userRepository.create(any())).thenReturn(saved); when(encryptionDecryptionUtil.decryptObject(saved, "UserSelf", User.class, ri())).thenReturn(saved); assertEquals(saved, userService.createUser(u, ri())); }
    @Test void createUser_noPwd() { User u = validUser(false); u.setPassword(null); when(userRepository.isUserPresent(anyString(), anyString(), any())).thenReturn(false); when(userRepository.create(any())).thenAnswer(i -> i.getArgument(0)); userService.createUser(u, ri()); assertNotNull(u.getPassword()); }
    @Test void createUser_dup() { when(userRepository.isUserPresent(anyString(), anyString(), any())).thenReturn(true); assertThrows(DuplicateUserNameException.class, () -> userService.createUser(validUser(false), ri())); }
    @Test void createUser_otpFail() { when(otpRepository.validateOtp(any())).thenReturn(false); assertThrows(OtpValidationPendingException.class, () -> userService.createUser(validUser(true), ri())); }
    @Test void createUser_invalid() { assertThrows(InvalidUserCreateException.class, () -> userService.createUser(User.builder().build(), ri())); }
    @Test void createCitizen_ok() { User u = validUser(false); when(userRepository.isUserPresent(anyString(), anyString(), any())).thenReturn(false); when(userRepository.create(any())).thenAnswer(i -> i.getArgument(0)); userService.createCitizen(u, ri()); assertEquals(UserType.CITIZEN, u.getType()); }
    @Test void createCitizen_badName() { UserService otpSvc = otpCitizenService(); assertThrows(UserNameNotValidException.class, () -> { User u = validUser(false); u.setUsername("abc"); otpSvc.createCitizen(u, ri()); }); }
    @Test void createCitizen_otpSetsMobile() {
        UserService otpSvc = otpCitizenService();
        ReflectionTestUtils.setField(otpSvc, "restTemplate", restTemplate);
        User u = validUser(false);
        when(userRepository.isUserPresent(anyString(), anyString(), any())).thenReturn(false);
        when(userRepository.create(any())).thenAnswer(i -> i.getArgument(0));
        otpSvc.createCitizen(u, ri());
        assertEquals(u.getUsername(), u.getMobileNumber());
    }
    @Test void createCitizen_digilockerMobile() {
        User u = validUser(false);
        u.setDigilockerRegistration(true);
        when(userRepository.isUserPresent(anyString(), anyString(), any())).thenReturn(false);
        when(userRepository.create(any())).thenAnswer(i -> i.getArgument(0));
        userService.createCitizen(u, ri());
        assertEquals(u.getUsername(), u.getMobileNumber());
    }
    @Test void registerWithLogin_ok() { User u = validUser(false); when(userRepository.isUserPresent(anyString(), anyString(), any())).thenReturn(false); when(userRepository.create(any())).thenAnswer(i -> i.getArgument(0)); when(restTemplate.postForEntity(anyString(), any(), eq(Map.class))).thenReturn(ResponseEntity.ok(Map.of("t", "1"))); assertNotNull(userService.registerWithLogin(u, ri())); }
    @Test void registerWithLogin_usesUserPasswordWhenOtpEmpty() {
        User u = validUser(false);
        u.setOtpReference("");
        when(userRepository.isUserPresent(anyString(), anyString(), any())).thenReturn(false);
        when(userRepository.create(any())).thenAnswer(i -> i.getArgument(0));
        when(restTemplate.postForEntity(anyString(), any(), eq(Map.class))).thenReturn(ResponseEntity.ok(Map.of()));
        userService.registerWithLogin(u, ri());
        verify(restTemplate).postForEntity(anyString(), any(), eq(Map.class));
    }
    @Test void registerWithLogin_err() { User u = validUser(false); when(userRepository.isUserPresent(anyString(), anyString(), any())).thenReturn(false); when(userRepository.create(any())).thenAnswer(i -> i.getArgument(0)); when(restTemplate.postForEntity(anyString(), any(), eq(Map.class))).thenThrow(new RuntimeException()); assertThrows(CustomException.class, () -> userService.registerWithLogin(u, ri())); }
    @Test void validateOtp() { when(otpRepository.validateOtp(any())).thenReturn(true); assertTrue(userService.validateOtp(validUser(false))); }
    @Test void updateWithoutOtp_ok() { User existing = updateUser().toBuilder().accountLocked(true).build(); User upd = updateUser().toBuilder().accountLocked(false).build(); when(userRepository.findAll(any())).thenReturn(List.of(existing), List.of(upd)); when(encryptionDecryptionUtil.decryptObject(upd, "UserSelf", User.class, riu())).thenReturn(upd); assertEquals(upd, userService.updateWithoutOtpValidation(upd, riu())); verify(userRepository).resetFailedLoginAttemptsForUser(upd.getUuid()); }
    @Test void updateWithoutOtp_roles() {
        User update = User.builder().uuid("uuid-1").roles(null).password(VALID_PASSWORD).tenantId("t").build();
        when(userRepository.findAll(any())).thenReturn(List.of(updateUser()));
        assertThrows(AtleastOneRoleCodeException.class, () -> userService.updateWithoutOtpValidation(update, riu()));
    }
    @Test void partialUpdate_notify() { User ex = profile("a@b.com"); User up = profile("c@b.com"); when(userRepository.findAll(any())).thenReturn(List.of(ex), List.of(up)); when(encryptionDecryptionUtil.decryptObject(ex, "UserSelf", User.class, riu())).thenReturn(ex); when(encryptionDecryptionUtil.decryptObject(up, "UserSelf", User.class, riu())).thenReturn(up); userService.partialUpdate(up, riu()); verify(notificationUtil).sendEmail(riu(), ex, up); }
    @Test void partialUpdate_deny() { User up = profile("a@b.com").toBuilder().loggedInUserId(2L).loggedInUserUuid("x").build(); when(userRepository.findAll(any())).thenReturn(List.of(profile("a@b.com"))); assertThrows(UserProfileUpdateDeniedException.class, () -> userService.partialUpdate(up, riu())); }
    @Test void updatePwd_loggedIn() { User u = updateUser(); when(userRepository.findAll(any())).thenReturn(List.of(u)); userService.updatePasswordForLoggedInUser(LoggedInUserUpdatePasswordRequest.builder().userName("user").tenantId("t").type(UserType.CITIZEN).existingPassword("o").newPassword(VALID_PASSWORD).build()); verify(userRepository).update(eq(u), eq(u), eq(u.getId()), eq(u.getUuid())); }
    @Test void updatePwd_mismatch() { User u = updateUser().toBuilder().password("p").build(); when(userRepository.findAll(any())).thenReturn(List.of(u)); when(passwordEncoder.matches("w", "p")).thenReturn(false); assertThrows(PasswordMismatchException.class, () -> userService.updatePasswordForLoggedInUser(LoggedInUserUpdatePasswordRequest.builder().userName("user").tenantId("t").type(UserType.CITIZEN).existingPassword("w").newPassword(VALID_PASSWORD).build())); }
    @Test void updatePwd_nonLoggedIn() {
        User u = updateUser().toBuilder().type(UserType.SYSTEM).mobileNumber("999").build();
        when(userRepository.findAll(any())).thenReturn(List.of(u));
        when(otpRepository.validateOtp(any())).thenReturn(true);
        userService.updatePasswordForNonLoggedInUser(NonLoggedInUserUpdatePasswordRequest.builder().userName("user").tenantId("t").type(UserType.SYSTEM).otpReference("1").newPassword(VALID_PASSWORD).build(), riu());
        verify(userRepository).update(any(), any(), eq(1L), eq("uuid-1"));
    }
    @Test void updatePwd_otpCitizenDisabled() {
        UserService otpSvc = otpCitizenService();
        User u = updateUser();
        when(userRepository.findAll(any())).thenReturn(List.of(u));
        LoggedInUserUpdatePasswordRequest req = LoggedInUserUpdatePasswordRequest.builder().userName("user").tenantId("t").type(UserType.CITIZEN).existingPassword("o").newPassword(VALID_PASSWORD).build();
        assertThrows(InvalidUpdatePasswordRequestException.class, () -> otpSvc.updatePasswordForLoggedInUser(req));
        assertThrows(InvalidUpdatePasswordRequestException.class, () -> otpSvc.updatePasswordForNonLoggedInUser(
                NonLoggedInUserUpdatePasswordRequest.builder().userName("user").tenantId("t").type(UserType.CITIZEN).otpReference("1").newPassword(VALID_PASSWORD).build(), riu()));
    }
    @Test void updatePwd_otpEmployeeDisabled() {
        UserService empOtpSvc = new UserService(userRepository, otpRepository, fileRepository, passwordEncoder,
                encryptionDecryptionUtil, 90, false, true, PWD_REGEX, 15, 8, addressRepository);
        User u = updateUser().toBuilder().type(UserType.EMPLOYEE).build();
        when(userRepository.findAll(any())).thenReturn(List.of(u));
        assertThrows(InvalidUpdatePasswordRequestException.class, () -> empOtpSvc.updatePasswordForLoggedInUser(
                LoggedInUserUpdatePasswordRequest.builder().userName("user").tenantId("t").type(UserType.EMPLOYEE).existingPassword("o").newPassword(VALID_PASSWORD).build()));
        assertThrows(InvalidUpdatePasswordRequestException.class, () -> empOtpSvc.updatePasswordForNonLoggedInUser(
                NonLoggedInUserUpdatePasswordRequest.builder().userName("user").tenantId("t").type(UserType.EMPLOYEE).otpReference("1").newPassword(VALID_PASSWORD).build(), riu()));
    }
    @Test void isAccountUnlockAble() {
        assertTrue(userService.isAccountUnlockAble(User.builder().accountLocked(false).build()));
        assertTrue(userService.isAccountUnlockAble(User.builder().accountLocked(true).accountLockedDate(System.currentTimeMillis() - TimeUnit.MINUTES.toMillis(60)).build()));
        assertFalse(userService.isAccountUnlockAble(User.builder().accountLocked(true).accountLockedDate(System.currentTimeMillis()).build()));
    }
    @Test void handleFailedLogin_lock() { User u = updateUser(); when(userRepository.fetchFailedAttemptsByUserAndTime(eq(u.getUuid()), anyLong())).thenReturn(List.of(new FailedLoginAttempt(u.getUuid(), "ip", 1L, true))); when(userRepository.findAll(any())).thenReturn(List.of(u)); assertThrows(BadCredentialsException.class, () -> userService.handleFailedLogin(u, "ip", riu())); }
    @Test void handleFailedLogin_insert() { User u = updateUser(); when(userRepository.fetchFailedAttemptsByUserAndTime(eq(u.getUuid()), anyLong())).thenReturn(List.of()); userService.handleFailedLogin(u, "ip", riu()); verify(userRepository).insertFailedLoginAttempt(any()); }
    @Test void validatePassword() { assertThrows(CustomException.class, () -> userService.validatePassword("x")); userService.validatePassword(VALID_PASSWORD); userService.validatePassword(""); }
    @Test void validatePassword_noLengthBounds() {
        UserService noBounds = new UserService(userRepository, otpRepository, fileRepository, passwordEncoder,
                encryptionDecryptionUtil, 90, false, false, PWD_REGEX, null, null, addressRepository);
        noBounds.validatePassword(VALID_PASSWORD);
    }
    @Test void encryptPwd_null() { assertNull(userService.encryptPwd(null)); }
    @Test void addressCrud() {
        Address a = Address.builder().city("c").pinCode("1").address("a").type(AddressType.PERMANENT).tenantId("t").build();
        when(userRepository.getUserIdByUuid("uid")).thenReturn(1L);
        when(addressRepository.getAddressV2(any())).thenReturn(Collections.emptyList());
        when(addressRepository.createAddressV2(any(), any(), any())).thenReturn(a);
        when(encryptionDecryptionUtil.decryptObject(a, UserConstants.USER_ADDRESS_ENCRYPTION_KEY, Address.class, null)).thenReturn(a);
        assertEquals(a, userService.createAddress("uid", a));
        when(addressRepository.getAddressV2(any())).thenReturn(List.of(a));
        assertEquals(1, userService.getAddress("uid", "t").size());
        Address upd = Address.builder().id(1L).userId(1L).city("c").pinCode("1").address("a").type(AddressType.PERMANENT).tenantId("t").build();
        assertNotNull(userService.updateAddress(upd));
    }
    @Test void getAddress_empty() { when(addressRepository.getAddressV2(any())).thenReturn(Collections.emptyList()); assertTrue(userService.getAddress("uid", "t").isEmpty()); }
    @Test void createAddress_duplicatePermanent() {
        Address existing = Address.builder().city("c").pinCode("1").address("a").type(AddressType.PERMANENT).build();
        Address dupe = Address.builder().city("c2").pinCode("2").address("b").type(AddressType.PERMANENT).tenantId("t").build();
        when(userRepository.getUserIdByUuid("uid")).thenReturn(1L);
        when(addressRepository.getAddressV2(any())).thenReturn(List.of(existing));
        assertThrows(IllegalArgumentException.class, () -> userService.createAddress("uid", dupe));
    }
    @Test void updateAddress_mandatoryAndMissing() {
        ReflectionTestUtils.setField(userService, "addressMandatoryFieldsEnabled", true);
        Address bad = Address.builder().id(1L).type(AddressType.OTHER).build();
        assertThrows(CustomException.class, () -> userService.updateAddress(bad));
        ArrayList<Address> withNull = new ArrayList<>();
        withNull.add(null);
        when(addressRepository.getAddressV2(any())).thenReturn(withNull);
        assertThrows(IllegalArgumentException.class, () -> userService.updateAddress(
                Address.builder().id(1L).userId(1L).city("c").pinCode("1").address("a").type(AddressType.OTHER).tenantId("t").build()));
    }
    @Test void createAddress_errors() {
        when(userRepository.getUserIdByUuid("x")).thenReturn(null);
        assertThrows(IllegalArgumentException.class, () -> userService.createAddress("x", Address.builder().build()));
        ReflectionTestUtils.setField(userService, "addressMandatoryFieldsEnabled", true);
        when(userRepository.getUserIdByUuid("uid")).thenReturn(1L);
        assertThrows(CustomException.class, () -> userService.createAddress("uid", Address.builder().type(AddressType.OTHER).build()));
    }
    @Test void createUserV2_searchV2() throws Exception { User u = validUser(false); when(userRepository.isUserPresent(anyString(), anyString(), any())).thenReturn(false); when(userRepository.createWithAddressV2(any())).thenAnswer(i -> i.getArgument(0)); userService.createUserWithAddressV2(u, ri()); User upd = updateUser().toBuilder().photo("f").tenantId("t").build(); when(userRepository.findAllV2(any())).thenReturn(List.of(upd)); when(fileRepository.getUrlByFileStoreId(anyString(), anyList())).thenReturn(Map.of("f", "url")); assertEquals(1, userService.searchUsersV2(UserSearchCriteria.builder().userName("user").tenantId("t").build(), true, ri()).size()); }
    @Test void createUserV2_noPassword() {
        User u = validUser(false);
        u.setPassword(null);
        when(userRepository.isUserPresent(anyString(), anyString(), any())).thenReturn(false);
        when(userRepository.createWithAddressV2(any())).thenAnswer(i -> i.getArgument(0));
        userService.createUserWithAddressV2(u, ri());
        assertNotNull(u.getPassword());
    }
    @Test void searchUsersV2_emptyAndFileStoreError() throws Exception {
        when(userRepository.findAllV2(any())).thenReturn(null);
        assertTrue(userService.searchUsersV2(UserSearchCriteria.builder().userName("u").tenantId("t").build(), true, ri()).isEmpty());
        User withPhoto = updateUser().toBuilder().photo("f").tenantId("t").build();
        when(userRepository.findAllV2(any())).thenReturn(List.of(withPhoto));
        when(fileRepository.getUrlByFileStoreId(anyString(), anyList())).thenThrow(new RuntimeException("fs"));
        assertEquals(1, userService.searchUsersV2(UserSearchCriteria.builder().userName("user").tenantId("t").build(), true, ri()).size());
    }
    @Test void searchUsersV2_alternateMobile() {
        UserSearchCriteria criteria = UserSearchCriteria.builder().userName("user").tenantId("t").mobileNumber("999").build();
        when(userRepository.findAllV2(any())).thenReturn(List.of());
        userService.searchUsersV2(criteria, true, ri());
        ArgumentCaptor<UserSearchCriteria> cap = ArgumentCaptor.forClass(UserSearchCriteria.class);
        verify(encryptionDecryptionUtil).encryptObject(cap.capture(), eq("User"), eq(UserSearchCriteria.class));
        assertEquals("999", cap.getValue().getAlternatemobilenumber());
    }
    @Test void updateUserV2_unlock() {
        User existing = updateUser().toBuilder().accountLocked(true).build();
        User upd = updateUser().toBuilder().accountLocked(false).build();
        when(userRepository.findAll(any())).thenReturn(List.of(existing), List.of(upd));
        when(encryptionDecryptionUtil.decryptObject(upd, "UserSelf", User.class, riu())).thenReturn(upd);
        assertEquals(upd, userService.updateUserV2(upd, riu()));
        verify(userRepository).resetFailedLoginAttemptsForUser(upd.getUuid());
    }
    @Test void updateDigilocker() {
        User in = validUser(false);
        in.setDigilockerid("d");
        assertThrows(IllegalArgumentException.class, () -> userService.updateDigilockerID(in, validUser(false).toBuilder().digilockerid("x").build(), ri()));
        User existing = validUser(false).toBuilder().id(1L).uuid("uuid-1").digilockerid("d").build();
        when(restTemplate.postForEntity(anyString(), any(), eq(Map.class))).thenReturn(ResponseEntity.ok(Map.of()));
        assertNotNull(userService.updateDigilockerID(in, existing, ri()));
        User existingNoDl = validUser(false).toBuilder().id(1L).uuid("uuid-1").build();
        assertNotNull(userService.updateDigilockerID(in, existingNoDl, ri()));
    }
    @Test void resetFailedAttempts() { userService.resetFailedLoginAttempts(User.builder().uuid("1").build()); userService.resetFailedLoginAttempts(org.egov.user.web.contract.auth.User.builder().uuid("2").build()); verify(userRepository).resetFailedLoginAttemptsForUser("1"); verify(userRepository).resetFailedLoginAttemptsForUser("2"); }
    @Test void removeTokens() { userService.removeTokensByUser(User.builder().username("u").build()); }
    @Test void tenantCitizen() { UserSearchCriteria c = UserSearchCriteria.builder().userName("u").tenantId("pb.city").type(UserType.CITIZEN).build(); when(userRepository.findAll(any())).thenReturn(List.of()); userService.searchUsers(c, true, ri()); ArgumentCaptor<UserSearchCriteria> cap = ArgumentCaptor.forClass(UserSearchCriteria.class); verify(encryptionDecryptionUtil).encryptObject(cap.capture(), eq("User"), eq(UserSearchCriteria.class)); assertEquals("pb", cap.getValue().getTenantId()); }

    private UserService otpCitizenService() { UserService s = new UserService(userRepository, otpRepository, fileRepository, passwordEncoder, encryptionDecryptionUtil, 90, true, false, PWD_REGEX, 15, 8, addressRepository); ReflectionTestUtils.setField(s, "createUserValidateName", true); return s; }
    private static User validUser(boolean otp) { return User.builder().username("9988776655").name("N").gender(Gender.MALE).type(UserType.CITIZEN).active(true).mobileNumber("9988776655").tenantId("t").otpReference("o").password(VALID_PASSWORD).roles(Set.of(Role.builder().code("C").name("C").build())).otpValidationMandatory(otp).uuid(UUID.randomUUID().toString()).build(); }
    private static User updateUser() { return User.builder().id(1L).uuid("uuid-1").username("user").tenantId("t").type(UserType.CITIZEN).password(VALID_PASSWORD).roles(Set.of(Role.builder().code("C").build())).build(); }
    private static User profile(String email) { return User.builder().id(1L).uuid("uuid-1").username("user").tenantId("t").type(UserType.CITIZEN).loggedInUserId(1L).loggedInUserUuid("uuid-1").emailId(email).password(VALID_PASSWORD).roles(Set.of(Role.builder().code("C").build())).build(); }
    private static RequestInfo ri() { return RequestInfo.builder().userInfo(org.egov.common.contract.request.User.builder().id(1L).uuid("uuid-1").build()).build(); }
    private static RequestInfo riu() { return ri(); }
    private static org.egov.user.web.contract.auth.User authUser() { return org.egov.user.web.contract.auth.User.builder().id(1L).uuid("uuid-1").type("CITIZEN").tenantId("t").roles(Set.of(new org.egov.user.web.contract.auth.Role("C", "C", "t"))).build(); }
    private static org.egov.user.web.contract.auth.User authUserNullRoles() { return org.egov.user.web.contract.auth.User.builder().id(1L).uuid("uuid-1").type("CITIZEN").tenantId("t").roles(null).build(); }
}