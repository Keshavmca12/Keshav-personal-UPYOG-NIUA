package org.egov.user.persistence.repository;

import org.egov.user.domain.model.Address;
import org.egov.user.domain.model.Role;
import org.egov.user.domain.model.User;
import org.egov.user.domain.model.UserSearchCriteria;
import org.egov.user.domain.model.enums.AddressType;
import org.egov.user.domain.model.enums.BloodGroup;
import org.egov.user.domain.model.enums.Gender;
import org.egov.user.domain.model.enums.UserType;
import org.egov.user.repository.builder.UserTypeQueryBuilder;
import org.egov.user.repository.rowmapper.UserResultSetExtractor;
import org.egov.user.repository.rowmapper.UserResultSetExtractorV2;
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
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class UserRepositoryPopulateBranchTest {

    @Mock private RoleRepository roleRepository;
    @Mock private UserTypeQueryBuilder userTypeQueryBuilder;
    @Mock private AddressRepository addressRepository;
    @Mock private UserResultSetExtractor userResultSetExtractor;
    @Mock private UserResultSetExtractorV2 userResultSetExtractorV2;
    @Mock private JdbcTemplate jdbcTemplate;
    @Mock private NamedParameterJdbcTemplate namedParameterJdbcTemplate;
    @Mock private AuditRepository auditRepository;
    private UserRepository userRepository;

    @BeforeEach
    void setUp() {
        userRepository = new UserRepository(roleRepository, userTypeQueryBuilder, addressRepository,
                userResultSetExtractor, jdbcTemplate, namedParameterJdbcTemplate, auditRepository);
        ReflectionTestUtils.setField(userRepository, "userResultSetExtractorV2", userResultSetExtractorV2);
        ReflectionTestUtils.setField(userRepository, "addressSoftUpdateFlag", false);
        ReflectionTestUtils.setField(userRepository, "addressMandatoryFieldsEnabled", false);
        when(userTypeQueryBuilder.getInsertUserQuery()).thenReturn("insert");
        when(userTypeQueryBuilder.getUpdateUserQuery()).thenReturn("update");
        when(userTypeQueryBuilder.getQueryV2(any(), any())).thenReturn("select-v2");
        lenient().when(jdbcTemplate.query(anyString(), any(Object[].class), eq(userResultSetExtractorV2)))
                .thenReturn(Collections.emptyList());
        when(jdbcTemplate.queryForObject(eq(UserTypeQueryBuilder.SELECT_NEXT_SEQUENCE_USER), eq(Long.class))).thenReturn(1L);
        when(roleRepository.findRolesByCode(any(), any())).thenReturn(Set.of(
                Role.builder().code("CITIZEN").name("C").description("d").tenantId("pb").build()));
    }

    @Test
    void populateStandardUserUpdateFields_exhaustiveNullBranches() {
        Date oldDob = new Date();
        Date oldExpiry = new Date();
        User oldUser = User.builder().password("oldPwd").mobileNumber("oldMob").dob(oldDob)
                .type(UserType.CITIZEN).photo("storedPhoto").passwordExpiryDate(oldExpiry)
                .bloodGroup(BloodGroup.A_POSITIVE).accountLocked(false).accountLockedDate(2L).build();
        User user = User.builder().password("newPwd").mobileNumber("newMob").dob(new Date())
                .type(UserType.EMPLOYEE).photo("local.png").passwordExpiryDate(new Date())
                .bloodGroup(BloodGroup.B_POSITIVE).accountLocked(true).accountLockedDate(9L)
                .gender(Gender.MALE).active(true).build();
        Map<String, Object> inputs = new HashMap<>();
        ReflectionTestUtils.invokeMethod(userRepository, "populateStandardUserUpdateFields", inputs, user, oldUser, 5L);
        assertEquals("newPwd", inputs.get("Password"));
        assertEquals("local.png", inputs.get("Photo"));
        assertEquals(UserType.EMPLOYEE.toString(), inputs.get("Type"));

        User sparse = User.builder().password("").mobileNumber(null).dob(null).type(null)
                .bloodGroup(null).accountLocked(null).accountLockedDate(null).photo("http://cdn/x").build();
        Map<String, Object> inputs2 = new HashMap<>();
        ReflectionTestUtils.invokeMethod(userRepository, "populateStandardUserUpdateFields", inputs2, sparse, oldUser, 5L);
        assertEquals("oldPwd", inputs2.get("Password"));
        assertEquals("storedPhoto", inputs2.get("Photo"));
        assertEquals("oldMob", inputs2.get("MobileNumber"));
        assertEquals(oldDob, inputs2.get("Dob"));
        assertEquals(UserType.CITIZEN.toString(), inputs2.get("Type"));
        assertEquals(BloodGroup.A_POSITIVE.toString(), inputs2.get("BloodGroup"));
    }

    @Test
    void create_withCorrespondenceAndPermanentAddresses() {
        User saved = userRepository.create(User.builder().tenantId("pb").username("c").type(UserType.CITIZEN)
                .roles(new HashSet<>(Set.of(Role.builder().code("CITIZEN").tenantId("pb").build())))
                .loggedInUserId(1L)
                .correspondenceAddress(Address.builder().type(AddressType.CORRESPONDENCE).address("a").city("c").pinCode("1").build())
                .permanentAddress(Address.builder().type(AddressType.PERMANENT).address("p").city("c").pinCode("1").build())
                .build());
        verify(addressRepository, times(2)).create(any(), anyLong(), anyString());
        assertEquals("c", saved.getUsername());
    }

    @Test
    void create_skipsRoleBatchWhenRoleSetEmpty() {
        clearInvocations(namedParameterJdbcTemplate);
        userRepository.create(User.builder().tenantId("pb").username("noroles").type(UserType.CITIZEN)
                .roles(new HashSet<>()).loggedInUserId(1L).build());
        verify(namedParameterJdbcTemplate, never()).batchUpdate(anyString(), any(Map[].class));
    }

    @Test
    void v2_create_update_enrich_and_roleFilter() {
        Role role = Role.builder().code("CITIZEN").tenantId("pb").build();
        userRepository.createWithAddressV2(User.builder().tenantId("pb").username("v2").roles(new HashSet<>())
                .loggedInUserId(1L).addresses(new HashSet<>()).build());

        userRepository.createWithAddressV2(User.builder().tenantId("pb").username("v2b").roles(new HashSet<>(Set.of(role)))
                .loggedInUserId(1L)
                .addresses(new HashSet<>(Set.of(Address.builder().build()))).build());

        User old = User.builder().id(1L).username("u").tenantId("pb").type(UserType.CITIZEN)
                .roles(new HashSet<>(Set.of(role))).password("p").mobileNumber("1").dob(new Date()).build();
        when(roleRepository.findRolesByCode(any(), any())).thenReturn(Set.of(
                Role.builder().code("EMPLOYEE").name("E").description("d").tenantId("pb").build()));
        userRepository.updateV2(User.builder().tenantId("pb")
                .roles(new HashSet<>(Set.of(Role.builder().code("EMPLOYEE").tenantId("pb").build()))).build(),
                old, 1L, "uuid");

        User nullRoles = User.builder().id(2L).tenantId("pb.amritsar").uuid("u2").roles(null).build();
        User known = User.builder().id(3L).tenantId("pb").uuid("u3")
                .roles(new HashSet<>(Set.of(Role.builder().code("CITIZEN").build()))).build();
        when(jdbcTemplate.query(anyString(), any(Object[].class), eq(userResultSetExtractorV2)))
                .thenReturn(List.of(nullRoles, known));
        when(roleRepository.findRolesByCode(any(), eq("pb"))).thenReturn(Set.of(
                Role.builder().code("CITIZEN").name("C").description("d").tenantId("pb").build()));
        userRepository.findAllV2(UserSearchCriteria.builder().tenantId("pb").build());

        ReflectionTestUtils.invokeMethod(userRepository, "validateAndEnrichRoles",
                List.of(User.builder().roles(null).tenantId("pb").build()));

        Role roleNoTenant = Role.builder().code("CITIZEN").build();
        userRepository.create(User.builder().tenantId("pb.amritsar").username("rt").type(UserType.CITIZEN)
                .roles(new HashSet<>(Set.of(roleNoTenant))).loggedInUserId(1L).build());

        User oldDigilocker = User.builder().id(1L).username("u").tenantId("pb").type(UserType.CITIZEN)
                .roles(new HashSet<>(Set.of(role))).password("p").mobileNumber("1").dob(new Date())
                .digilockerRegistration(true).build();
        userRepository.update(User.builder().tenantId("pb").digilockerRegistration(true).build(), oldDigilocker, 1L, "uuid");

        when(jdbcTemplate.queryForList(anyString(), any(Object[].class), eq(Long.class))).thenReturn(List.of(9L));
        when(jdbcTemplate.query(anyString(), any(Object[].class), eq(userResultSetExtractor)))
                .thenReturn(List.of(User.builder().id(9L).build()));
        userRepository.findAll(UserSearchCriteria.builder().tenantId("pb").roleCodes(List.of("CITIZEN")).id(List.of(9L, 10L)).build());

        ReflectionTestUtils.invokeMethod(userRepository, "enrichRoles",
                List.of(User.builder().id(99L).uuid("only-null").tenantId("pb").roles(null).build()));
    }
}