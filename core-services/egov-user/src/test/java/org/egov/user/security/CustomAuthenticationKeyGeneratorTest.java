package org.egov.user.security;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.oauth2.server.authorization.OAuth2Authorization;
import org.springframework.test.util.ReflectionTestUtils;
import java.util.Map;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;
class CustomAuthenticationKeyGeneratorTest {
    private final CustomAuthenticationKeyGenerator generator = new CustomAuthenticationKeyGenerator();
    @BeforeEach void setUp() { ReflectionTestUtils.setField(generator, "hashAlgorithm", "MD5"); }
    @Test void extractKey() {
        OAuth2Authorization a = mock(OAuth2Authorization.class);
        when(a.getRegisteredClientId()).thenReturn("c");
        when(a.getPrincipalName()).thenReturn("u");
        when(a.getAuthorizedScopes()).thenReturn(Set.of("read"));
        when(a.getAttributes()).thenReturn(Map.of("tenantId", "pb"));
        assertEquals(32, generator.extractKey(a).length());
    }

    @Test void extractKey_nullOptionalFields() {
        OAuth2Authorization sparse = mock(OAuth2Authorization.class);
        when(sparse.getRegisteredClientId()).thenReturn("c");
        when(sparse.getPrincipalName()).thenReturn(null);
        when(sparse.getAuthorizedScopes()).thenReturn(Set.of());
        when(sparse.getAttributes()).thenReturn(Map.of("tenantId", ""));
        assertEquals(32, generator.extractKey(sparse).length());
        when(sparse.getAttributes()).thenReturn(null);
        assertEquals(32, generator.extractKey(sparse).length());
    }

    @Test void legacy() {
        assertEquals(32, generator.extractKeyFromAuthentication(new UsernamePasswordAuthenticationToken("u","p"),"c",Set.of("read")).length());
        assertEquals(32, generator.extractKeyFromAuthentication(null, null, null).length());
    }

    @Test void extractKey_attributesWithoutTenant() {
        OAuth2Authorization auth = mock(OAuth2Authorization.class);
        when(auth.getRegisteredClientId()).thenReturn("c");
        when(auth.getPrincipalName()).thenReturn("u");
        when(auth.getAuthorizedScopes()).thenReturn(null);
        when(auth.getAttributes()).thenReturn(Map.of("other", "x"));
        assertEquals(32, generator.extractKey(auth).length());

        OAuth2Authorization emptyTenant = mock(OAuth2Authorization.class);
        when(emptyTenant.getRegisteredClientId()).thenReturn("c");
        when(emptyTenant.getPrincipalName()).thenReturn("u");
        when(emptyTenant.getAuthorizedScopes()).thenReturn(Set.of("read"));
        when(emptyTenant.getAttributes()).thenReturn(Map.of("tenantId", ""));
        assertEquals(32, generator.extractKey(emptyTenant).length());

        assertEquals(32, generator.extractKeyFromAuthentication(
                new UsernamePasswordAuthenticationToken("u", "p"), "c", Set.of()).length());
    }

    @Test void invalidHashAlgorithmThrows() {
        ReflectionTestUtils.setField(generator, "hashAlgorithm", "NOT_A_REAL_HASH");
        assertThrows(IllegalStateException.class, () -> generator.extractKeyFromAuthentication(
                new UsernamePasswordAuthenticationToken("u", "p"), "c", Set.of("read")));
    }
}
