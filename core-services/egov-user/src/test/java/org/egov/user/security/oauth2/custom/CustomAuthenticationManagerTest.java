package org.egov.user.security.oauth2.custom;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.*;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CustomAuthenticationManagerTest {

    @Mock private AuthenticationProvider supportingProvider;
    @Mock private AuthenticationProvider nonSupportingProvider;
    private CustomAuthenticationManager manager;

    @BeforeEach
    void setUp() {
        manager = new CustomAuthenticationManager(List.of(nonSupportingProvider, supportingProvider));
    }

    @Test
    void authenticate_success_erasesCredentialsByDefault() {
        UsernamePasswordAuthenticationToken input = new UsernamePasswordAuthenticationToken("u", "secret");
        UsernamePasswordAuthenticationToken result =
                new UsernamePasswordAuthenticationToken("u", "secret", List.of(new SimpleGrantedAuthority("ROLE_X")));
        when(nonSupportingProvider.supports(UsernamePasswordAuthenticationToken.class)).thenReturn(false);
        when(supportingProvider.supports(UsernamePasswordAuthenticationToken.class)).thenReturn(true);
        when(supportingProvider.authenticate(input)).thenReturn(result);

        Authentication out = manager.authenticate(input);
        assertSame(result, out);
        assertNull(out.getCredentials());
    }

    @Test
    void authenticate_keepsCredentialsWhenEraseDisabled() {
        manager.setEraseCredentialsAfterAuthentication(false);
        UsernamePasswordAuthenticationToken input = new UsernamePasswordAuthenticationToken("u", "secret");
        UsernamePasswordAuthenticationToken result =
                new UsernamePasswordAuthenticationToken("u", "secret", List.of());
        when(supportingProvider.supports(any())).thenReturn(true);
        when(supportingProvider.authenticate(input)).thenReturn(result);
        assertEquals("secret", manager.authenticate(input).getCredentials());
    }

    @Test
    void authenticate_rethrowsAccountStatusException() {
        UsernamePasswordAuthenticationToken input = new UsernamePasswordAuthenticationToken("u", "p");
        when(supportingProvider.supports(any())).thenReturn(true);
        when(supportingProvider.authenticate(input)).thenThrow(new LockedException("locked"));
        assertThrows(LockedException.class, () -> manager.authenticate(input));
    }

    @Test
    void authenticate_throwsLastAuthenticationException() {
        UsernamePasswordAuthenticationToken input = new UsernamePasswordAuthenticationToken("u", "p");
        when(supportingProvider.supports(any())).thenReturn(true);
        when(supportingProvider.authenticate(input)).thenThrow(new BadCredentialsException("bad"));
        BadCredentialsException ex = assertThrows(BadCredentialsException.class, () -> manager.authenticate(input));
        assertEquals("bad", ex.getMessage());
    }

    @Test
    void authenticate_noProviderSupports() {
        UsernamePasswordAuthenticationToken input = new UsernamePasswordAuthenticationToken("u", "p");
        when(supportingProvider.supports(any())).thenReturn(false);
        BadCredentialsException ex = assertThrows(BadCredentialsException.class, () -> manager.authenticate(input));
        assertTrue(ex.getMessage().contains("AUTHENTICATION_FAILURE"));
    }

    @Test
    void copyDetails_whenDestHasNoDetails() {
        UsernamePasswordAuthenticationToken input = new UsernamePasswordAuthenticationToken("u", "p");
        input.setDetails("detail");
        UsernamePasswordAuthenticationToken result = new UsernamePasswordAuthenticationToken("u", null, List.of());
        when(supportingProvider.supports(any())).thenReturn(true);
        when(supportingProvider.authenticate(input)).thenReturn(result);
        manager.authenticate(input);
        assertEquals("detail", result.getDetails());
    }

    @Test
    void getAuthenticationProviders() {
        assertEquals(2, manager.getAuthenticationProviders().size());
    }

    @Test
    void authenticate_triesNextProviderWhenFirstReturnsNull() {
        AuthenticationProvider first = mock(AuthenticationProvider.class);
        AuthenticationProvider second = mock(AuthenticationProvider.class);
        manager = new CustomAuthenticationManager(List.of(first, second));
        UsernamePasswordAuthenticationToken input = new UsernamePasswordAuthenticationToken("u", "p");
        UsernamePasswordAuthenticationToken result =
                new UsernamePasswordAuthenticationToken("u", null, List.of(new SimpleGrantedAuthority("ROLE_X")));
        when(first.supports(any())).thenReturn(true);
        when(second.supports(any())).thenReturn(true);
        when(first.authenticate(input)).thenReturn(null);
        when(second.authenticate(input)).thenReturn(result);
        assertSame(result, manager.authenticate(input));
    }

    @Test
    void authenticate_rethrowsInternalAuthenticationServiceException() {
        UsernamePasswordAuthenticationToken input = new UsernamePasswordAuthenticationToken("u", "p");
        when(supportingProvider.supports(any())).thenReturn(true);
        when(supportingProvider.authenticate(input))
                .thenThrow(new InternalAuthenticationServiceException("internal"));
        assertThrows(InternalAuthenticationServiceException.class, () -> manager.authenticate(input));
    }

    @Test
    void copyDetails_skipsWhenDestinationAlreadyHasDetails() {
        UsernamePasswordAuthenticationToken input = new UsernamePasswordAuthenticationToken("u", "p");
        input.setDetails("from-source");
        UsernamePasswordAuthenticationToken result = new UsernamePasswordAuthenticationToken("u", null, List.of());
        result.setDetails("existing");
        when(supportingProvider.supports(any())).thenReturn(true);
        when(supportingProvider.authenticate(input)).thenReturn(result);
        manager.authenticate(input);
        assertEquals("existing", result.getDetails());
    }

    @Test
    void authenticate_nonCredentialsContainerResultKeepsErasePath() {
        manager.setEraseCredentialsAfterAuthentication(true);
        UsernamePasswordAuthenticationToken input = new UsernamePasswordAuthenticationToken("u", "secret");
        Authentication result = mock(Authentication.class);
        when(supportingProvider.supports(any())).thenReturn(true);
        when(supportingProvider.authenticate(input)).thenReturn(result);
        assertSame(result, manager.authenticate(input));
    }
}