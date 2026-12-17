package org.egov.user.security.oauth2.custom.authproviders;

import jakarta.servlet.http.HttpServletRequest;
import org.egov.tracer.model.ServiceCallException;
import org.egov.user.domain.exception.DuplicateUserNameException;
import org.egov.user.domain.exception.UserNotFoundException;
import org.egov.user.domain.model.Address;
import org.egov.user.domain.model.Role;
import org.egov.user.domain.model.User;
import org.egov.user.domain.model.UserSearchCriteria;
import org.egov.user.domain.model.enums.UserType;
import org.egov.user.domain.service.UserService;
import org.egov.user.domain.service.utils.EncryptionDecryptionUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CustomAuthenticationProviderTest {

    @Mock private UserService userService;
    @Mock private EncryptionDecryptionUtil encryptionDecryptionUtil;
    @Mock private HttpServletRequest request;

    private CustomAuthenticationProvider provider;
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @BeforeEach
    void setUp() {
        provider = new CustomAuthenticationProvider(userService);
        ReflectionTestUtils.setField(provider, "passwordEncoder", passwordEncoder);
        ReflectionTestUtils.setField(provider, "encryptionDecryptionUtil", encryptionDecryptionUtil);
        ReflectionTestUtils.setField(provider, "request", request);
        ReflectionTestUtils.setField(provider, "citizenLoginPasswordOtpEnabled", false);
        ReflectionTestUtils.setField(provider, "employeeLoginPasswordOtpEnabled", false);
        ReflectionTestUtils.setField(provider, "fixedOTPPassword", "123456");
        ReflectionTestUtils.setField(provider, "fixedOTPEnabled", false);
    }

    @Test
    void supports_usernamePasswordToken() {
        assertTrue(provider.supports(UsernamePasswordAuthenticationToken.class));
        assertFalse(provider.supports(String.class));
    }

    @Test
    void authenticate_missingDetails() {
        var auth = new UsernamePasswordAuthenticationToken("u", "p");
        assertThrows(BadCredentialsException.class, () -> provider.authenticate(auth));
    }

    @Test
    void authenticate_invalidDetailsFormat() {
        var auth = new UsernamePasswordAuthenticationToken("u", "p");
        auth.setDetails("not-a-map");
        assertThrows(BadCredentialsException.class, () -> provider.authenticate(auth));
    }

    @Test
    void authenticate_missingTenantId() {
        var auth = token("u", "p", Map.of("userType", "CITIZEN"));
        assertThrows(BadCredentialsException.class, () -> provider.authenticate(auth));
    }

    @Test
    void authenticate_userNull() {
        var auth = token("u", "p", details("t", "EMPLOYEE"));
        when(userService.getUniqueUser(any(), any(), any(), any())).thenReturn(null);
        assertThrows(BadCredentialsException.class, () -> provider.authenticate(auth));
    }

    @Test
    void authenticate_userNotFoundException() {
        var auth = token("u", "p", details("t", "EMPLOYEE"));
        when(userService.getUniqueUser(any(), any(), any(), any()))
                .thenThrow(new UserNotFoundException(new UserSearchCriteria()));
        assertThrows(BadCredentialsException.class, () -> provider.authenticate(auth));
    }

    @Test
    void authenticate_duplicateUser() {
        var auth = token("u", "p", details("t", "EMPLOYEE"));
        when(userService.getUniqueUser(any(), any(), any(), any()))
                .thenThrow(new DuplicateUserNameException(new UserSearchCriteria()));
        assertThrows(BadCredentialsException.class, () -> provider.authenticate(auth));
    }

    @Test
    void authenticate_lockedNotUnlockable() {
        var auth = token("u", "p", details("t", "EMPLOYEE"));
        User locked = baseUser("u").accountLocked(true).build();
        when(userService.getUniqueUser(any(), any(), any(), any())).thenReturn(locked);
        when(userService.isAccountUnlockAble(locked)).thenReturn(false);
        assertThrows(BadCredentialsException.class, () -> provider.authenticate(auth));
    }

    @Test
    void authenticate_unlockAndPasswordSuccess() {
        String raw = "Secret@1";
        String encoded = passwordEncoder.encode(raw);
        var auth = token("u", raw, details("t", "EMPLOYEE"));
        User locked = baseUser("u").password(encoded).accountLocked(true)
                .permanentAddress(Address.builder().city("C").build())
                .roles(Set.of(Role.builder().code("EMP").name("E").tenantId("t").build())).build();
        User unlocked = locked.toBuilder().accountLocked(false).build();
        when(userService.getUniqueUser(any(), any(), any(), any())).thenReturn(locked);
        when(userService.isAccountUnlockAble(locked)).thenReturn(true);
        when(userService.updateWithoutOtpValidation(any(), any())).thenReturn(unlocked);
        doNothing().when(userService).resetFailedLoginAttempts(any(org.egov.user.web.contract.auth.User.class));
        when(encryptionDecryptionUtil.decryptObject(anyList(), eq("UserSelf"), eq(User.class), any()))
                .thenReturn(List.of(unlocked));

        assertNotNull(provider.authenticate(auth));
        verify(userService).resetFailedLoginAttempts(any(org.egov.user.web.contract.auth.User.class));
    }

    @Test
    void authenticate_wrongPassword() {
        var auth = token("u", "wrong", details("t", "EMPLOYEE"));
        User user = baseUser("u").password(passwordEncoder.encode("right")).build();
        when(userService.getUniqueUser(any(), any(), any(), any())).thenReturn(user);
        assertThrows(BadCredentialsException.class, () -> provider.authenticate(auth));
    }

    @Test
    void authenticate_citizenFixedOtp() {
        ReflectionTestUtils.setField(provider, "citizenLoginPasswordOtpEnabled", true);
        ReflectionTestUtils.setField(provider, "fixedOTPEnabled", true);
        var auth = token("cit", "123456", details("t", "CITIZEN"));
        User user = baseUser("cit").build();
        when(userService.getUniqueUser(any(), any(), any(), any())).thenReturn(user);
        when(encryptionDecryptionUtil.decryptObject(anyList(), anyString(), any(), any())).thenReturn(List.of(user));
        assertNotNull(provider.authenticate(auth));
        verify(userService, never()).validateOtp(any());
    }

    @Test
    void authenticate_otpValidation_internalCall() {
        ReflectionTestUtils.setField(provider, "citizenLoginPasswordOtpEnabled", true);
        Map<String, String> d = details("t", "CITIZEN");
        d.put("isInternal", "true");
        var auth = token("cit", "otp", d);
        User user = baseUser("cit").build();
        when(userService.getUniqueUser(any(), any(), any(), any())).thenReturn(user);
        when(encryptionDecryptionUtil.decryptObject(anyList(), anyString(), any(), any())).thenReturn(List.of(user));
        assertNotNull(provider.authenticate(auth));
        verify(userService, never()).validateOtp(any());
    }

    @Test
    void authenticate_otpValidation_serviceCall() {
        ReflectionTestUtils.setField(provider, "citizenLoginPasswordOtpEnabled", true);
        var auth = token("cit", "999999", details("t", "CITIZEN"));
        User user = baseUser("cit").build();
        when(userService.getUniqueUser(any(), any(), any(), any())).thenReturn(user);
        when(userService.validateOtp(any())).thenReturn(true);
        when(encryptionDecryptionUtil.decryptObject(anyList(), anyString(), any(), any())).thenReturn(List.of(user));
        assertNotNull(provider.authenticate(auth));
    }

    @Test
    void authenticate_otpValidationFails() {
        ReflectionTestUtils.setField(provider, "citizenLoginPasswordOtpEnabled", true);
        var auth = token("cit", "bad", details("t", "CITIZEN"));
        User user = baseUser("cit").build();
        when(userService.getUniqueUser(any(), any(), any(), any())).thenReturn(user);
        when(userService.validateOtp(any())).thenReturn(false);
        assertThrows(BadCredentialsException.class, () -> provider.authenticate(auth));
    }

    @Test
    void authenticate_otpServiceCallException() {
        ReflectionTestUtils.setField(provider, "citizenLoginPasswordOtpEnabled", true);
        var auth = token("cit", "bad", details("t", "CITIZEN"));
        User user = baseUser("cit").build();
        when(userService.getUniqueUser(any(), any(), any(), any())).thenReturn(user);
        when(userService.validateOtp(any())).thenThrow(new ServiceCallException("otp down"));
        assertThrows(BadCredentialsException.class, () -> provider.authenticate(auth));
    }

    @Test
    void authenticate_decryptFailureContinues() {
        String raw = "Secret@1";
        var auth = token("u", raw, details("t", "EMPLOYEE"));
        User user = baseUser("u").password(passwordEncoder.encode(raw)).build();
        when(userService.getUniqueUser(any(), any(), any(), any())).thenReturn(user);
        when(encryptionDecryptionUtil.decryptObject(anyList(), anyString(), any(), any()))
                .thenThrow(new RuntimeException("decrypt"));
        assertNotNull(provider.authenticate(auth));
    }

    @Test
    void authenticate_defaultUserTypeCitizen() {
        String raw = "Secret@1";
        var auth = token("u", raw, Map.of("tenantId", "t"));
        User user = baseUser("u").password(passwordEncoder.encode(raw)).type(UserType.CITIZEN).build();
        when(userService.getUniqueUser(any(), eq("t"), eq(UserType.CITIZEN), any())).thenReturn(user);
        when(encryptionDecryptionUtil.decryptObject(anyList(), anyString(), any(), any())).thenReturn(List.of(user));
        assertNotNull(provider.authenticate(auth));
    }

    private static UsernamePasswordAuthenticationToken token(String user, String pass, Map<String, String> details) {
        var auth = new UsernamePasswordAuthenticationToken(user, pass);
        auth.setDetails(details);
        return auth;
    }

    private static Map<String, String> details(String tenantId, String userType) {
        Map<String, String> m = new HashMap<>();
        m.put("tenantId", tenantId);
        m.put("userType", userType);
        return m;
    }

    private static User.UserBuilder baseUser(String username) {
        return User.builder().id(1L).uuid("uuid").username(username).name("N").active(true)
                .tenantId("t").type(UserType.EMPLOYEE);
    }
}