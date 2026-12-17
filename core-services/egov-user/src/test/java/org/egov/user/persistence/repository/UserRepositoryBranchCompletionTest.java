package org.egov.user.persistence.repository;

import org.egov.user.domain.model.Address;
import org.egov.user.domain.model.Role;
import org.egov.user.domain.model.User;
import org.egov.user.domain.model.enums.AddressType;
import org.egov.user.domain.model.enums.UserType;
import org.egov.user.repository.builder.UserTypeQueryBuilder;
import org.egov.user.repository.rowmapper.UserResultSetExtractor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class UserRepositoryBranchCompletionTest {

    @Mock private RoleRepository roleRepository;
    @Mock private UserTypeQueryBuilder userTypeQueryBuilder;
    @Mock private AddressRepository addressRepository;
    @Mock private UserResultSetExtractor userResultSetExtractor;
    @Mock private JdbcTemplate jdbcTemplate;
    @Mock private NamedParameterJdbcTemplate namedParameterJdbcTemplate;
    @Mock private AuditRepository auditRepository;
    private UserRepository userRepository;

    @BeforeEach
    void setUp() {
        userRepository = new UserRepository(roleRepository, userTypeQueryBuilder, addressRepository,
                userResultSetExtractor, jdbcTemplate, namedParameterJdbcTemplate, auditRepository);
        ReflectionTestUtils.setField(userRepository, "addressSoftUpdateFlag", false);
        ReflectionTestUtils.setField(userRepository, "addressMandatoryFieldsEnabled", false);
        when(userTypeQueryBuilder.getInsertUserQuery()).thenReturn("insert");
        when(userTypeQueryBuilder.getUpdateUserQuery()).thenReturn("update");
        when(jdbcTemplate.queryForObject(eq(UserTypeQueryBuilder.SELECT_NEXT_SEQUENCE_USER), eq(Long.class))).thenReturn(77L);
        when(roleRepository.findRolesByCode(any(), any())).thenReturn(Set.of(
                Role.builder().code("CITIZEN").name("C").description("d").tenantId("pb").build()));
    }

    @Test
    void create_skipsRolesWhenEmpty_andOptionalAddresses() {
        User created = userRepository.create(User.builder().tenantId("pb.amritsar").username("x").type(UserType.CITIZEN)
                .roles(new HashSet<>()).loggedInUserId(1L).correspondenceAddress(
                        Address.builder().type(AddressType.CORRESPONDENCE).address("a").city("c").pinCode("1").build())
                .build());
        assertDoesNotThrow(() -> created.getId());
        verify(namedParameterJdbcTemplate, never()).batchUpdate(anyString(), any(Map[].class));
    }

    @Test
    void enrichRoles_unknownRoleInMdms() {
        User u = User.builder().id(1L).tenantId("pb.x").uuid("u1")
                .roles(new HashSet<>(Set.of(Role.builder().code("UNKNOWN").build()))).build();
        when(roleRepository.findRolesByCode(any(), eq("pb"))).thenReturn(Set.of(
                Role.builder().code("CITIZEN").name("C").description("d").tenantId("pb").build()));
        ReflectionTestUtils.invokeMethod(userRepository, "enrichRoles", List.of(u));
    }

    @Test
    void update_skipsRoleUpdateWhenUnchanged() {
        Role role = Role.builder().code("CITIZEN").tenantId("pb").build();
        User oldUser = User.builder().id(1L).username("u").tenantId("pb").type(UserType.CITIZEN)
                .roles(new HashSet<>(Set.of(role))).password("p").mobileNumber("9").dob(new java.util.Date()).build();
        userRepository.update(User.builder().tenantId("pb").roles(new HashSet<>(Set.of(role))).build(), oldUser, 1L, "uuid");
        verify(roleRepository, times(0)).findRolesByCode(any(), any());
    }

    @Test
    void validateAndEnrichRoles_emptyListNoOp() {
        ReflectionTestUtils.invokeMethod(userRepository, "validateAndEnrichRoles", Collections.emptyList());
    }
}