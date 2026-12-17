package org.egov.user.security.oauth2.custom.authproviders;

import org.egov.user.domain.exception.DuplicateUserNameException;
import org.egov.user.domain.exception.UserNotFoundException;
import org.egov.user.domain.model.Address;
import org.egov.user.domain.model.Role;
import org.egov.user.domain.model.SecureUser;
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
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.preauth.PreAuthenticatedAuthenticationToken;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Set;

import java.util.LinkedHashMap;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CustomPreAuthenticatedProviderTest {

    @Mock private UserService userService;
    @Mock private EncryptionDecryptionUtil encryptionDecryptionUtil;

    private CustomPreAuthenticatedProvider provider;

    @BeforeEach
    void setUp() {
        provider = new CustomPreAuthenticatedProvider();
        ReflectionTestUtils.setField(provider, "userService", userService);
        ReflectionTestUtils.setField(provider, "encryptionDecryptionUtil", encryptionDecryptionUtil);
    }

    @Test
    void supports_preAuthenticatedToken() {
        assertTrue(provider.supports(PreAuthenticatedAuthenticationToken.class));
        assertFalse(provider.supports(UsernamePasswordAuthenticationToken.class));
    }

    @Test
    void authenticate_missingTenantId() {
        SecureUser su = secureUser("user");
        var details = new LinkedHashMap<String, String>();
        details.put("userType", "CITIZEN");
        UsernamePasswordAuthenticationToken inner = new UsernamePasswordAuthenticationToken(su, null);
        inner.setDetails(details);
        PreAuthenticatedAuthenticationToken auth = new PreAuthenticatedAuthenticationToken(inner, null);
        assertThrows(BadCredentialsException.class, () -> provider.authenticate(auth));
    }

    @Test
    void authenticate_invalidUserType() {
        SecureUser su = secureUser("user");
        var details = new LinkedHashMap<String, String>();
        details.put("tenantId", "t");
        details.put("userType", "INVALID");
        UsernamePasswordAuthenticationToken inner = new UsernamePasswordAuthenticationToken(su, null);
        inner.setDetails(details);
        assertThrows(BadCredentialsException.class,
                () -> provider.authenticate(new PreAuthenticatedAuthenticationToken(inner, null)));
    }

    @Test
    void authenticate_userNotFound() {
        var auth = authToken("missing", "t", "CITIZEN");
        when(userService.getUniqueUser(eq("missing"), eq("t"), eq(UserType.CITIZEN), any()))
                .thenThrow(new UserNotFoundException(new UserSearchCriteria()));
        assertThrows(BadCredentialsException.class, () -> provider.authenticate(auth));
    }

    @Test
    void authenticate_duplicateUser() {
        var auth = authToken("dup", "t", "CITIZEN");
        when(userService.getUniqueUser(any(), any(), any(), any()))
                .thenThrow(new DuplicateUserNameException(new UserSearchCriteria()));
        assertThrows(BadCredentialsException.class, () -> provider.authenticate(auth));
    }

    @Test
    void authenticate_lockedAccount() {
        var auth = authToken("locked", "t", "CITIZEN");
        User user = user("locked", true);
        when(userService.getUniqueUser(any(), any(), any(), any())).thenReturn(user);
        assertThrows(BadCredentialsException.class, () -> provider.authenticate(auth));
    }

    @Test
    void authenticate_emptyUserType() {
        SecureUser su = secureUser("user");
        var details = new LinkedHashMap<String, String>();
        details.put("tenantId", "t");
        details.put("userType", "");
        UsernamePasswordAuthenticationToken inner = new UsernamePasswordAuthenticationToken(su, null);
        inner.setDetails(details);
        assertThrows(BadCredentialsException.class,
                () -> provider.authenticate(new PreAuthenticatedAuthenticationToken(inner, null)));
    }

    @Test
    void authenticate_accountLockedNullTreatedAsLocked() {
        var auth = authToken("nullLock", "t", "CITIZEN");
        User user = user("nullLock", false);
        user.setAccountLocked(null);
        when(userService.getUniqueUser(any(), any(), any(), any())).thenReturn(user);
        assertThrows(BadCredentialsException.class, () -> provider.authenticate(auth));
    }

    @Test
    void authenticate_success_withoutAddressOrRoles() {
        var auth = authToken("plain", "t", "CITIZEN");
        User user = user("plain", false);
        user.setRoles(null);
        user.setPermanentAddress(null);
        when(userService.getUniqueUser(any(), any(), any(), any())).thenReturn(user);
        Authentication result = provider.authenticate(auth);
        assertEquals("plain", ((SecureUser) result.getPrincipal()).getUsername());
    }

    @Test
    void authenticate_success_withAddress() {
        var auth = authToken("ok", "t", "CITIZEN");
        User user = user("ok", false);
        user.setPermanentAddress(Address.builder().city("CityX").build());
        user.setRoles(Set.of(Role.builder().code("CITIZEN").name("C").tenantId("t").build()));
        when(userService.getUniqueUser(any(), any(), any(), any())).thenReturn(user);

        Authentication result = provider.authenticate(auth);
        assertInstanceOf(PreAuthenticatedAuthenticationToken.class, result);
        assertEquals("ok", ((SecureUser) result.getPrincipal()).getUsername());
    }

    private static PreAuthenticatedAuthenticationToken authToken(String userName, String tenantId, String userType) {
        UsernamePasswordAuthenticationToken inner = new UsernamePasswordAuthenticationToken(secureUser(userName), null);
        var details = new LinkedHashMap<String, String>();
        details.put("tenantId", tenantId);
        details.put("userType", userType);
        inner.setDetails(details);
        return new PreAuthenticatedAuthenticationToken(inner, null);
    }

    private static SecureUser secureUser(String userName) {
        return new SecureUser(org.egov.user.web.contract.auth.User.builder()
                .userName(userName).id(1L).uuid("u").active(true).type("CITIZEN").tenantId("t").build());
    }

    @Test
    void toAuthRole_nullRoles() {
        @SuppressWarnings("unchecked")
        Set<org.egov.user.web.contract.auth.Role> roles =
                ReflectionTestUtils.invokeMethod(provider, "toAuthRole", (Object) null);
        assertTrue(roles.isEmpty());
    }

    private static User user(String name, boolean locked) {
        return User.builder().id(1L).uuid("u").username(name).name("N").active(true)
                .type(UserType.CITIZEN).tenantId("t").accountLocked(locked).build();
    }
}