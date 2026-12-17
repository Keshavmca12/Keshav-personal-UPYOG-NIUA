#!/usr/bin/env python3
"""Generate JaCoCo coverage unit tests for egov-user."""
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1] / "src/test/java/org/egov/user"

TESTS = {
"domain/service/utils/EncryptionDecryptionUtilTest.java": r'''package org.egov.user.domain.service.utils;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.egov.common.contract.request.RequestInfo;
import org.egov.common.contract.request.Role;
import org.egov.common.contract.request.User;
import org.egov.encryption.EncryptionService;
import org.egov.encryption.audit.AuditService;
import org.egov.tracer.model.CustomException;
import org.egov.user.domain.model.Address;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EncryptionDecryptionUtilTest {

    @Mock private EncryptionService encryptionService;
    @Mock private AuditService auditService;
    private ObjectMapper objectMapper;
    private EncryptionDecryptionUtil util;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        util = new EncryptionDecryptionUtil(encryptionService);
        ReflectionTestUtils.setField(util, "auditService", auditService);
        ReflectionTestUtils.setField(util, "objectMapper", objectMapper);
        ReflectionTestUtils.setField(util, "stateLevelTenantId", "pb");
        ReflectionTestUtils.setField(util, "abacEnabled", true);
    }

    @Test void encryptNull() { assertNull(util.encryptObject(null, "User", Map.class)); }

    @Test void encryptSuccess() throws Exception {
        var encrypted = objectMapper.createObjectNode().put("name", "enc");
        doReturn(encrypted).when(encryptionService).encryptJson(any(), eq("User"), eq("pb"));
        var result = util.encryptObject(Map.of("name", "n"), "User", Map.class);
        assertEquals("enc", result.get("name"));
    }

    @Test void encryptFailure() throws Exception {
        doThrow(new RuntimeException("x")).when(encryptionService).encryptJson(any(), anyString(), anyString());
        assertEquals("ENCRYPTION_ERROR", assertThrows(CustomException.class,
                () -> util.encryptObject("x", "User", String.class)).getCode());
    }

    @Test void decryptPlainUser() {
        var user = org.egov.user.domain.model.User.builder().uuid("u").mobileNumber("plain").build();
        assertSame(user, util.decryptObject(user, "User", org.egov.user.domain.model.User.class, null));
    }

    @Test void decryptEncryptedUser() throws Exception {
        var enc = org.egov.user.domain.model.User.builder().uuid("u").mobileNumber("1|c").roles(
                new HashSet<>(List.of(org.egov.user.domain.model.Role.builder().code("ADMIN").build()))).build();
        var dec = org.egov.user.domain.model.User.builder().uuid("u").mobileNumber("plain").build();
        doReturn(List.of(dec)).when(encryptionService).decryptJson(any(), any(), anyString(), anyString(), any());
        org.egov.user.domain.model.User out = util.decryptObject(enc, "User", org.egov.user.domain.model.User.class,
                RequestInfo.builder().userInfo(User.builder().uuid("o").type("EMPLOYEE").roles(new ArrayList<>()).build()).build());
        assertEquals("plain", out.getMobileNumber());
        assertEquals(1, out.getRoles().size());
    }

    @Test void decryptFailure() throws Exception {
        var enc = org.egov.user.domain.model.User.builder().mobileNumber("2|c").build();
        doThrow(new RuntimeException()).when(encryptionService).decryptJson(any(), any(), anyString(), anyString(), any());
        assertEquals("DECRYPTION_ERROR", assertThrows(CustomException.class,
                () -> util.decryptObject(enc, "User", org.egov.user.domain.model.User.class, null)).getCode());
    }

    @Test void selfAndKeyHelpers() {
        var du = org.egov.user.domain.model.User.builder().uuid("same").build();
        assertTrue(util.isUserDecryptingForSelf(du, User.builder().uuid("same").build()));
        ReflectionTestUtils.setField(util, "abacEnabled", false);
        assertEquals("AbacDisabled", util.getKeyToDecrypt(du, User.builder().build()).get("purpose"));
        ReflectionTestUtils.setField(util, "abacEnabled", true);
        assertEquals("Address", util.getKeyToDecrypt(new Address(), User.builder().build()).get("key"));
    }
}
''',
"web/contract/UserRequestV2Test.java": r'''package org.egov.user.web.contract;

import org.egov.user.domain.model.Address;
import org.egov.user.domain.model.Role;
import org.egov.user.domain.model.User;
import org.egov.user.domain.model.enums.*;
import org.junit.jupiter.api.Test;

import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;

class UserRequestV2Test {
    @Test void roundTrip() {
        User domain = User.builder().username("u").name("n").gender(Gender.FEMALE)
                .bloodGroup(BloodGroup.A_POSITIVE).roles(Set.of(Role.builder().code("C").name("r").build())).build();
        UserRequestV2 c = new UserRequestV2(domain);
        assertThat(c.getGender()).isEqualTo("FEMALE");
        UserRequestV2 req = UserRequestV2.builder().name("n").userName("u").gender("Male").bloodGroup("O+")
                .type(UserType.CITIZEN).tenantId("t").roles(Set.of(RoleRequest.builder().code("CITIZEN").build()))
                .addresses(Set.of(Address.builder().city("c").address("a").pinCode("1").type(AddressType.PERMANENT).build()))
                .build();
        User mapped = req.toDomain(1L, "uuid", true);
        assertEquals(Gender.MALE, mapped.getGender());
        assertFalse(mapped.getActive());
    }
}
''',
"web/contract/UserSearchRequestV2Test.java": r'''package org.egov.user.web.contract;

import org.egov.user.domain.model.enums.UserType;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class UserSearchRequestV2Test {
    @Test void toDomain() {
        UserSearchRequestV2 r = new UserSearchRequestV2();
        r.setUserType("CITIZEN");
        r.setPageSize(10);
        assertThat(r.toDomain().getType()).isEqualTo(UserType.CITIZEN);
        assertThat(r.toDomain().getLimit()).isEqualTo(10);
    }
}
''',
"web/contract/UserSearchResponseContentTest.java": r'''package org.egov.user.web.contract;

import org.egov.user.domain.model.Address;
import org.egov.user.domain.model.Role;
import org.egov.user.domain.model.User;
import org.egov.user.domain.model.enums.*;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class UserSearchResponseContentTest {
    @Test void mapsUser() {
        User u = User.builder().username("u").gender(Gender.FEMALE).bloodGroup(BloodGroup.A_POSITIVE)
                .permanentAddress(Address.builder().address("a").city("c").pinCode("p").build())
                .roles(Set.of(Role.builder().code("CITIZEN").build())).build();
        UserSearchResponseContent c = new UserSearchResponseContent(u);
        assertEquals("a", c.getPermanentAddress());
        assertEquals(Gender.FEMALE, c.toUser().getGender());
    }

    @Test void invalidGender() {
        UserSearchResponseContent c = new UserSearchResponseContent();
        c.setGender("bad");
        assertThrows(RuntimeException.class, c::toUser);
    }
}
''',
"web/contract/WebContractDtoTest.java": r'''package org.egov.user.web.contract;

import org.egov.common.contract.request.RequestInfo;
import org.egov.common.contract.request.User;
import org.egov.common.contract.response.ResponseInfo;
import org.egov.user.domain.model.enums.UserType;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class WebContractDtoTest {
    @Test void wrappers() {
        UserRequest ur = UserRequest.builder().userName("u").name("n").build();
        RequestInfo ri = RequestInfo.builder().userInfo(User.builder().id(1L).uuid("u").build()).build();
        assertNotNull(new CreateUserRequest(ri, ur).toDomain(true));
        assertNotNull(new CreateUserRequestV2(ri, UserRequestV2.builder().userName("u").name("n").build()).toDomain(true));
        assertNotNull(new UserSearchResponse(new ResponseInfo(), List.of()));
        assertEquals(1, new UserResponse(new ResponseInfo(), List.of(ur)).getUser().size());
        assertNotNull(new AddressRequest());
        assertNotNull(new AddressResponse(new ResponseInfo(), List.of()));
        assertNotNull(Otp.builder().userType(UserType.CITIZEN).validationSuccessful(true).build());
    }
}
''',
"web/contract/auth/CustomUserDetailsTest.java": r'''package org.egov.user.web.contract.auth;

import org.egov.user.domain.model.SecureUser;
import org.egov.user.domain.model.UserDetail;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class CustomUserDetailsTest {
    @Test void fromUserDetail() {
        User au = User.builder().id(1L).userName("u").name("n").active(true).tenantId("t").uuid("id")
                .roles(Set.of(new Role(org.egov.user.domain.model.Role.builder().code("CITIZEN").build()))).build();
        CustomUserDetails d = new CustomUserDetails(new UserDetail(new SecureUser(au), List.of()));
        assertEquals(1L, d.getId());
        assertEquals("u", d.getUserName());
    }
}
''',
"web/contract/auth/AuthContractTest.java": r'''package org.egov.user.web.contract.auth;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AuthContractTest {
    @Test void rolesNeverNull() {
        assertNotNull(User.builder().userName("u").roles(null).build().getRoles());
    }

    @Test void roleFromDomain() {
        assertEquals("A", new Role(org.egov.user.domain.model.Role.builder().code("A").name("n").tenantId("t").build()).getCode());
    }
}
''',
"domain/model/UpdateRequestTest.java": r'''package org.egov.user.domain.model;

import org.egov.user.domain.model.enums.*;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class UpdateRequestTest {
    @Test void maps() {
        User u = User.builder().username("u").name("n").gender(Gender.FEMALE).bloodGroup(BloodGroup.O_POSITIVE)
                .permanentAddress(Address.builder().address("a").city("c").pinCode("p").build())
                .roles(Set.of(Role.builder().code("CITIZEN").build())).build();
        UpdateRequest r = new UpdateRequest(u);
        assertEquals("a", r.getPermanentAddress());
        assertEquals(Gender.FEMALE, r.toDomain(1L, true).getGender());
    }
}
''',
"domain/model/SecureUserTest.java": r'''package org.egov.user.domain.model;

import org.egov.user.web.contract.auth.User;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class SecureUserTest {
    @Test void nullUser() { assertThrows(UsernameNotFoundException.class, () -> new SecureUser(null)); }

    @Test void mapsUser() {
        User u = User.builder().userName("u").active(true).tenantId("t")
                .roles(Set.of(new org.egov.user.web.contract.auth.Role(
                        org.egov.user.domain.model.Role.builder().code("ADMIN").build()))).build();
        SecureUser s = new SecureUser(u);
        assertEquals("u", s.getUsername());
        assertEquals(1, s.getRoleCodes().size());
    }
}
''',
"domain/model/UserExtendedCoverageTest.java": r'''package org.egov.user.domain.model;

import org.egov.user.domain.exception.InvalidUserCreateException;
import org.egov.user.domain.model.enums.UserType;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class UserExtendedCoverageTest {
    @Test void v2Validation() {
        User u = User.builder().username("u").name("n").mobileNumber("9").active(true).type(UserType.CITIZEN)
                .tenantId("t").roles(Set.of(Role.builder().code("C").build())).build();
        u.validateNewUserV2Simple(true);
        assertThrows(InvalidUserCreateException.class, () -> User.builder().username("u").build().validateNewUserV2(true));
    }

    @Test void helpers() {
        User u = new User();
        u.addAddressItem(Address.builder().city("c").build());
        u.addRolesItem(Role.builder().code("R").build());
        u.setRoles(null);
        assertNotNull(u.getRoles());
        assertNotNull(new User().toUser(User.builder().username("x").roles(null).build()).getRoles());
        assertEquals(1, User.builder().correspondenceAddress(Address.builder().city("c").build()).build()
                .getPermanentAndCorrespondenceAddresses().size());
    }
}
''',
"domain/model/DomainModelDtoTest.java": r'''package org.egov.user.domain.model;

import org.egov.common.contract.response.ResponseInfo;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DomainModelDtoTest {
    @Test void dtos() {
        assertEquals("m", new SMSRequest("9", "m").getMessage());
        assertNotNull(Email.builder().subject("s").build());
        assertNotNull(new UpdateResponse(new ResponseInfo(), List.of()));
        TokenWrapper tw = new TokenWrapper();
        tw.setAccessToken("t");
        assertEquals("t", tw.getAccessToken());
        assertNotNull(new UserDetail(new SecureUser(org.egov.user.web.contract.auth.User.builder().userName("u").active(true).build()), List.of()));
    }
}
''',
"web/adapters/errors/UserRequestErrorAdapterTest.java": r'''package org.egov.user.web.adapters.errors;

import org.egov.user.domain.model.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserRequestErrorAdapterTest {
    @Mock User user;
    UserRequestErrorAdapter adapter;

    @BeforeEach void init() { adapter = new UserRequestErrorAdapter(); }

    @Test void allFields() {
        when(user.isTypeAbsent()).thenReturn(true);
        when(user.isMobileNumberAbsent()).thenReturn(true);
        when(user.isUsernameAbsent()).thenReturn(true);
        when(user.isNameAbsent()).thenReturn(true);
        when(user.isTenantIdAbsent()).thenReturn(true);
        when(user.isRolesAbsent()).thenReturn(true);
        when(user.isOtpReferenceAbsent()).thenReturn(true);
        when(user.isCorrespondenceAddressInvalid()).thenReturn(true);
        when(user.isPermanentAddressInvalid()).thenReturn(true);
        assertEquals(9, adapter.adapt(user).getError().getFields().size());
    }

    @Test void none() { assertEquals(0, adapter.adapt(user).getError().getFields().size()); }
}
''',
"web/adapters/errors/UserUpdateErrorAdapterTest.java": r'''package org.egov.user.web.adapters.errors;

import org.egov.user.domain.model.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserUpdateErrorAdapterTest {
    @Mock User user;
    UserUpdateErrorAdapter adapter;

    @BeforeEach void init() { adapter = new UserUpdateErrorAdapter(); }

    @Test void errors() {
        when(user.isTenantIdAbsent()).thenReturn(true);
        when(user.isPermanentAddressInvalid()).thenReturn(true);
        when(user.isCorrespondenceAddressInvalid()).thenReturn(true);
        assertEquals(3, adapter.adapt(user).getError().getFields().size());
    }

    @Test void none() { assertEquals(0, adapter.adapt(user).getError().getFields().size()); }
}
''',
}

def main():
    for rel, body in TESTS.items():
        path = ROOT / rel
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(body.strip() + "\n")
        print("wrote", path)

if __name__ == "__main__":
    main()