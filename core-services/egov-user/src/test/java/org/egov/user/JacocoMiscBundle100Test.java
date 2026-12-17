package org.egov.user;

import org.egov.user.domain.model.Address;
import org.egov.user.domain.model.Role;
import org.egov.user.domain.model.SecureUser;
import org.egov.user.domain.model.User;
import org.egov.user.domain.model.enums.UserType;
import org.egov.user.domain.service.utils.UserConstants;
import org.egov.user.testutil.EqualsHashCodeBranches;
import org.egov.user.web.contract.UserSearchResponseContent;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.oauth2.server.authorization.OAuth2Authorization;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class JacocoMiscBundle100Test {

    @Test
    void userConstantsAndUserValidationBranches() throws Exception {
        assertNotNull(UserConstants.USER_ADDRESS_ENCRYPTION_KEY);
        assertNotNull(UserConstants.class.getDeclaredConstructor().newInstance());
        assertNotNull(UserConstants.ADDRESS_INACTIVE_STATUS);
        User otpAbsent = User.builder().username("u").otpValidationMandatory(false).build();
        assertFalse(otpAbsent.isOtpReferenceAbsent());
        User withCorr = User.builder()
                .correspondenceAddress(Address.builder().address("a").city("c").pinCode("1").build())
                .permanentAddress(null).build();
        assertEquals(1, withCorr.getPermanentAndCorrespondenceAddresses().size());
    }

    @Test
    void secureUser_branches() {
        var inactive = org.egov.user.web.contract.auth.User.builder().userName("u").active(false).tenantId("pb").build();
        assertFalse(new SecureUser(inactive).isAccountNonLocked());
        var nullRoles = org.egov.user.web.contract.auth.User.builder().userName("u").active(true).roles(null).build();
        assertTrue(new SecureUser(nullRoles).getRoleCodes().isEmpty());
    }

    @Test
    void userSearchResponseContent_constructorRolesLog() {
        User domain = User.builder().id(1L).uuid("u").username("u").roles(
                Set.of(Role.builder().code("C").name("Citizen").tenantId("pb").build())).build();
        assertNotNull(new UserSearchResponseContent(domain));
        UserSearchResponseContent bare = new UserSearchResponseContent();
        bare.setPermanentAddress("a");
        bare.setPermanentCity("c");
        bare.setPermanentPinCode("1");
        bare.setCorrespondenceCity("d");
        assertNotNull(bare.toUser().getPermanentAddress());
        assertNotNull(bare.toUser().getCorrespondenceAddress());
    }

    @Test
    void customAuthKeyGenerator_remainingBranches() {
        var generator = new org.egov.user.security.CustomAuthenticationKeyGenerator();
        ReflectionTestUtils.setField(generator, "hashAlgorithm", "MD5");
        OAuth2Authorization withTenantNull = mock(OAuth2Authorization.class);
        when(withTenantNull.getRegisteredClientId()).thenReturn("c");
        when(withTenantNull.getPrincipalName()).thenReturn("u");
        when(withTenantNull.getAuthorizedScopes()).thenReturn(Set.of("read"));
        java.util.Map<String, Object> attrs = new java.util.HashMap<>();
        attrs.put("tenantId", null);
        when(withTenantNull.getAttributes()).thenReturn(attrs);
        generator.extractKey(withTenantNull);
        assertEquals(32, generator.extractKeyFromAuthentication(
                new UsernamePasswordAuthenticationToken(null, "p"), "c", Set.of("read")).length());
    }
}