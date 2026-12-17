package org.egov.user.security.oauth2.custom.authproviders;

import org.egov.user.domain.model.Address;
import org.egov.user.domain.model.Role;
import org.egov.user.domain.model.User;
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
class CustomAuthenticationProviderBranchTest {

    @Mock private UserService userService;
    @Mock private EncryptionDecryptionUtil encryptionDecryptionUtil;
    private CustomAuthenticationProvider provider;
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @BeforeEach
    void setUp() {
        provider = new CustomAuthenticationProvider(userService);
        ReflectionTestUtils.setField(provider, "passwordEncoder", passwordEncoder);
        ReflectionTestUtils.setField(provider, "encryptionDecryptionUtil", encryptionDecryptionUtil);
        ReflectionTestUtils.setField(provider, "citizenLoginPasswordOtpEnabled", false);
        ReflectionTestUtils.setField(provider, "employeeLoginPasswordOtpEnabled", false);
        ReflectionTestUtils.setField(provider, "fixedOTPEnabled", false);
        ReflectionTestUtils.setField(provider, "fixedOTPPassword", "");
    }

    @Test
    void authenticate_nullPasswordAndUnexpectedError() {
        var auth = new UsernamePasswordAuthenticationToken("u", null);
        auth.setDetails(Map.of("tenantId", "t", "userType", "EMPLOYEE"));
        when(userService.getUniqueUser(any(), any(), any(), any()))
                .thenThrow(new RuntimeException("db down"));
        assertThrows(BadCredentialsException.class, () -> provider.authenticate(auth));
    }

    @Test
    void authenticate_employeeOtpAndInternalPasswordPath() {
        ReflectionTestUtils.setField(provider, "employeeLoginPasswordOtpEnabled", true);
        String raw = "Secret@1";
        Map<String, String> d = new HashMap<>();
        d.put("tenantId", "t");
        d.put("userType", "EMPLOYEE");
        d.put("isInternal", "true");
        var auth = new UsernamePasswordAuthenticationToken("emp", raw);
        auth.setDetails(d);
        User user = User.builder().id(1L).uuid("u").username("emp").password(passwordEncoder.encode(raw))
                .active(true).tenantId("t").type(UserType.EMPLOYEE).accountLocked(null).build();
        when(userService.getUniqueUser(any(), any(), any(), any())).thenReturn(user);
        when(encryptionDecryptionUtil.decryptObject(anyList(), anyString(), any(), any())).thenReturn(List.of(user));
        assertNotNull(provider.authenticate(auth));
    }

    @Test
    void authenticate_decryptReturnsEmptyListAndRoleBranches() {
        String raw = "Secret@1";
        var auth = token("u", raw, details("t", "EMPLOYEE"));
        User user = User.builder().id(1L).uuid("u").username("u").password(passwordEncoder.encode(raw))
                .active(null).tenantId("t").type(UserType.EMPLOYEE).roles(null)
                .permanentAddress(Address.builder().city("City").build()).build();
        when(userService.getUniqueUser(any(), any(), any(), any())).thenReturn(user);
        when(encryptionDecryptionUtil.decryptObject(anyList(), anyString(), any(), any()))
                .thenReturn(List.of());
        assertNotNull(provider.authenticate(auth));
    }

    @Test
    void authenticate_citizenFixedOtpMismatchFallsThroughToOtpService() {
        ReflectionTestUtils.setField(provider, "citizenLoginPasswordOtpEnabled", true);
        ReflectionTestUtils.setField(provider, "fixedOTPEnabled", true);
        ReflectionTestUtils.setField(provider, "fixedOTPPassword", "111111");
        var auth = token("cit", "222222", details("t", "CITIZEN"));
        User user = User.builder().id(1L).uuid("u").username("cit").active(true).tenantId("t").type(UserType.CITIZEN)
                .roles(Set.of(Role.builder().code("CITIZEN").name("C").tenantId("t").build())).build();
        when(userService.getUniqueUser(any(), any(), any(), any())).thenReturn(user);
        when(userService.validateOtp(any())).thenReturn(true);
        when(encryptionDecryptionUtil.decryptObject(anyList(), anyString(), any(), any())).thenReturn(List.of(user));
        assertNotNull(provider.authenticate(auth));
    }

    @Test
    void authenticate_tenantExtractionFailure() {
        var auth = new UsernamePasswordAuthenticationToken("u", "p");
        auth.setDetails(Map.of("userType", "CITIZEN"));
        assertThrows(BadCredentialsException.class, () -> provider.authenticate(auth));
    }

    @Test
    void getUser_mapsNullActiveTypeAndRoles() {
        User domain = User.builder().id(1L).uuid("u").username("u").active(null).type(null).roles(null).build();
        var contract = ReflectionTestUtils.invokeMethod(provider, "getUser", domain);
        assertNotNull(contract);
    }

    @Test
    void authenticate_passwordWithExplicitNonInternalFlag() {
        String raw = "Secret@1";
        Map<String, String> d = details("t", "EMPLOYEE");
        d.put("isInternal", "FALSE");
        var auth = token("emp", raw, d);
        User user = User.builder().id(1L).uuid("u").username("emp").password(passwordEncoder.encode(raw))
                .active(true).tenantId("t").type(UserType.EMPLOYEE).roles(Set.of(
                        Role.builder().code("EMP").name("E").tenantId("t").build())).build();
        when(userService.getUniqueUser(any(), any(), any(), any())).thenReturn(user);
        when(encryptionDecryptionUtil.decryptObject(anyList(), anyString(), any(), any())).thenReturn(List.of(user));
        assertNotNull(provider.authenticate(auth));
    }

    @Test
    void authenticate_passwordInternalCallStillValidatesPassword() {
        String raw = "Secret@1";
        Map<String, String> d = details("t", "EMPLOYEE");
        d.put("isInternal", "true");
        var auth = token("emp", raw, d);
        User user = User.builder().id(1L).uuid("u").username("emp").password(passwordEncoder.encode(raw))
                .active(true).tenantId("t").type(UserType.EMPLOYEE).accountLocked(Boolean.FALSE).build();
        when(userService.getUniqueUser(any(), any(), any(), any())).thenReturn(user);
        when(encryptionDecryptionUtil.decryptObject(anyList(), anyString(), any(), any())).thenReturn(List.of(user));
        assertNotNull(provider.authenticate(auth));
    }

    @Test
    void getUserType_defaultsWhenDetailsNotMap() {
        var auth = new UsernamePasswordAuthenticationToken("u", "p");
        auth.setDetails("not-map");
        assertEquals("CITIZEN", ReflectionTestUtils.invokeMethod(provider, "getUserType", auth));
    }

    @Test
    void toAuthRole_nullReturnsEmptySet() {
        @SuppressWarnings("unchecked")
        Set<org.egov.user.web.contract.auth.Role> roles =
                ReflectionTestUtils.invokeMethod(provider, "toAuthRole", (Object) null);
        assertTrue(roles.isEmpty());
    }

    @Test
    void authenticate_accountLockedExplicitFalseSkipsUnlockBlock() {
        String raw = "Secret@1";
        var auth = token("emp", raw, details("t", "EMPLOYEE"));
        User user = User.builder().id(1L).uuid("u").username("emp").password(passwordEncoder.encode(raw))
                .active(true).tenantId("t").type(UserType.EMPLOYEE).accountLocked(Boolean.FALSE)
                .roles(Set.of(Role.builder().code("EMP").name("E").tenantId("t").build()))
                .permanentAddress(Address.builder().city("C").build()).build();
        when(userService.getUniqueUser(any(), any(), any(), any())).thenReturn(user);
        when(encryptionDecryptionUtil.decryptObject(anyList(), anyString(), any(), any())).thenReturn(List.of(user));
        assertNotNull(provider.authenticate(auth));
    }

    @Test
    void authenticate_citizenOtpFixedOtpNullAndEmptyBranches() {
        ReflectionTestUtils.setField(provider, "citizenLoginPasswordOtpEnabled", true);
        ReflectionTestUtils.setField(provider, "fixedOTPEnabled", true);
        ReflectionTestUtils.setField(provider, "fixedOTPPassword", null);
        var auth = token("cit", "111111", details("t", "CITIZEN"));
        User user = User.builder().id(1L).uuid("u").username("cit").active(true).tenantId("t").type(UserType.CITIZEN)
                .roles(Set.of(Role.builder().code("CITIZEN").name("C").tenantId("t").build())).build();
        when(userService.getUniqueUser(any(), any(), any(), any())).thenReturn(user);
        when(userService.validateOtp(any())).thenReturn(true);
        when(encryptionDecryptionUtil.decryptObject(anyList(), anyString(), any(), any())).thenReturn(List.of(user));
        assertNotNull(provider.authenticate(auth));

        ReflectionTestUtils.setField(provider, "fixedOTPPassword", "");
        assertNotNull(provider.authenticate(token("cit2", "222222", details("t", "CITIZEN"))));
    }

    @Test
    void authenticate_decryptBlockWithNullRolesAndNullUserType() {
        String raw = "Secret@1";
        var auth = token("u", raw, Map.of("tenantId", "t"));
        User user = User.builder().id(1L).uuid("u").username("u").password(passwordEncoder.encode(raw))
                .active(true).tenantId("t").type(null).roles(null)
                .permanentAddress(Address.builder().build()).build();
        when(userService.getUniqueUser(any(), any(), any(), any())).thenReturn(user);
        when(encryptionDecryptionUtil.decryptObject(anyList(), anyString(), any(), any())).thenReturn(null);
        assertNotNull(provider.authenticate(auth));
    }

    @Test
    void getUser_nullRolesLogBranch() {
        User domain = User.builder().id(1L).uuid("u").username("u").active(true).roles(null).build();
        assertNotNull(ReflectionTestUtils.invokeMethod(provider, "getUser", domain));
    }

    @Test
    void authenticate_decryptSkipsWhenRolesNull() {
        String raw = "Secret@1";
        var auth = token("u", raw, details("t", "EMPLOYEE"));
        User user = User.builder().id(1L).uuid("u").username("u").password(passwordEncoder.encode(raw))
                .active(true).tenantId("t").type(UserType.EMPLOYEE).roles(null).build();
        when(userService.getUniqueUser(any(), any(), any(), any())).thenReturn(user);
        when(encryptionDecryptionUtil.decryptObject(anyList(), anyString(), any(), any())).thenReturn(List.of(user));
        assertNotNull(provider.authenticate(auth));
    }

    @Test
    void getUser_permanentCityNullSkipsBuilderField() {
        User domain = User.builder().id(1L).uuid("u").username("u").active(true).tenantId("t")
                .type(UserType.EMPLOYEE).roles(Set.of(Role.builder().code("E").name("E").tenantId("t").build()))
                .permanentAddress(Address.builder().build()).build();
        var authUser = ReflectionTestUtils.invokeMethod(provider, "getUser", domain);
        assertNotNull(authUser);
    }

    @Test
    void getUser_logsNonNullRoles() {
        User domain = User.builder().id(1L).uuid("u").username("u").active(true).tenantId("t")
                .type(UserType.EMPLOYEE)
                .roles(Set.of(Role.builder().code("E").name("Emp").tenantId("t").build()))
                .permanentAddress(Address.builder().city("City").build()).build();
        assertNotNull(ReflectionTestUtils.invokeMethod(provider, "getUser", domain));
    }

    @Test
    void authenticate_otpInternalFalseStillValidates() {
        ReflectionTestUtils.setField(provider, "citizenLoginPasswordOtpEnabled", true);
        Map<String, String> d = details("t", "CITIZEN");
        d.put("isInternal", "false");
        var auth = token("cit", "999999", d);
        User user = User.builder().id(1L).uuid("u").username("cit").active(true).tenantId("t").type(UserType.CITIZEN)
                .roles(Set.of(Role.builder().code("CITIZEN").name("C").tenantId("t").build())).build();
        when(userService.getUniqueUser(any(), any(), any(), any())).thenReturn(user);
        when(userService.validateOtp(any())).thenReturn(true);
        when(encryptionDecryptionUtil.decryptObject(anyList(), anyString(), any(), any())).thenReturn(List.of(user));
        assertNotNull(provider.authenticate(auth));
    }

    @Test
    void isPasswordMatch_nullAuthenticationDetails() {
        String raw = "Secret@1";
        User user = User.builder().id(1L).username("u").password(passwordEncoder.encode(raw)).build();
        assertTrue((Boolean) ReflectionTestUtils.invokeMethod(
                provider, "isPasswordMatch", false, raw, user, new UsernamePasswordAuthenticationToken("u", raw)));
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
}