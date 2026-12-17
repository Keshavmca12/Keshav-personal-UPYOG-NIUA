package org.egov.user.persistence.repository;

import org.egov.tracer.model.CustomException;
import org.egov.user.domain.model.Address;
import org.egov.user.domain.model.Role;
import org.egov.user.domain.model.User;
import org.egov.user.domain.model.UserSearchCriteria;
import org.egov.user.domain.model.enums.AddressType;
import org.egov.user.domain.model.enums.BloodGroup;
import org.egov.user.domain.model.enums.Gender;
import org.egov.user.domain.model.enums.GuardianRelation;
import org.egov.user.domain.model.enums.UserType;
import org.egov.user.persistence.dto.FailedLoginAttempt;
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
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.core.namedparam.SqlParameterSource;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class UserRepositoryUnitTest {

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
        ReflectionTestUtils.setField(userRepository, "addressMandatoryFieldsEnabled", false);
        ReflectionTestUtils.setField(userRepository, "addressSoftUpdateFlag", false);
        when(userTypeQueryBuilder.getInsertUserQuery()).thenReturn("insert-user");
        when(userTypeQueryBuilder.getUpdateUserQuery()).thenReturn("update-user");
        when(userTypeQueryBuilder.getDigilockerUpdateQuery()).thenReturn("digilocker-update");
        when(userTypeQueryBuilder.getQuery(any(), any())).thenReturn("find-users");
        when(userTypeQueryBuilder.getQueryV2(any(), any())).thenReturn("find-users-v2");
        when(userTypeQueryBuilder.getQueryUserRoleSearch(any(), any())).thenReturn("role-users");
        when(userTypeQueryBuilder.getUserPresentByUserNameAndTenant()).thenReturn("count-user");
        when(userTypeQueryBuilder.getUserIdByUuid()).thenReturn("user-id-by-uuid");
        when(jdbcTemplate.queryForObject(eq(UserTypeQueryBuilder.SELECT_NEXT_SEQUENCE_USER), eq(Long.class))).thenReturn(50L);
    }

    @Test void isUserPresent_reflectsCount() {
        when(namedParameterJdbcTemplate.queryForObject(anyString(), anyMap(), eq(Integer.class))).thenReturn(2, 0, null);
        assertTrue(userRepository.isUserPresent("u", "pb", UserType.CITIZEN));
        assertFalse(userRepository.isUserPresent("u", "pb", UserType.CITIZEN));
        assertFalse(userRepository.isUserPresent("u", "pb", UserType.CITIZEN));
    }

    @Test void findAll_enrichesRolesAndHandlesRoleFilter() {
        User user = User.builder().id(1L).tenantId("pb.amritsar").uuid("u1")
                .roles(new HashSet<>(Set.of(Role.builder().code("CITIZEN").build()))).build();
        when(jdbcTemplate.query(anyString(), any(Object[].class), eq(userResultSetExtractor))).thenReturn(List.of(user));
        when(roleRepository.findRolesByCode(any(), eq("pb"))).thenReturn(Set.of(
                Role.builder().code("CITIZEN").name("Citizen").description("d").tenantId("pb").build()));
        assertEquals("Citizen", userRepository.findAll(UserSearchCriteria.builder().tenantId("pb.amritsar").build())
                .get(0).getRoles().iterator().next().getName());

        when(jdbcTemplate.queryForList(anyString(), any(Object[].class), eq(Long.class))).thenReturn(Collections.emptyList());
        assertTrue(userRepository.findAll(UserSearchCriteria.builder().tenantId("pb").roleCodes(List.of("CITIZEN")).build()).isEmpty());
    }

    @Test void create_andUpdate_paths() {
        Role role = Role.builder().code("CITIZEN").tenantId("pb").build();
        when(roleRepository.findRolesByCode(any(), any())).thenReturn(Set.of(
                Role.builder().code("CITIZEN").name("Citizen").description("d").tenantId("pb").build()));
        User toCreate = User.builder().username("new").tenantId("pb.amritsar").roles(new HashSet<>(Set.of(role)))
                .correspondenceAddress(Address.builder().type(AddressType.CORRESPONDENCE).address("a").city("c").pinCode("1").build())
                .loggedInUserId(8L).gender(Gender.TRANSGENDER).bloodGroup(BloodGroup.AB_NEGATIVE)
                .guardianRelation(GuardianRelation.FATHER).type(UserType.CITIZEN).build();
        assertEquals(50L, userRepository.create(toCreate).getId());

        Role oldRole = Role.builder().code("CITIZEN").tenantId("pb").build();
        User oldUser = User.builder().id(1L).username("u").tenantId("pb").type(UserType.CITIZEN)
                .roles(new HashSet<>(Set.of(oldRole))).password("old").mobileNumber("1").dob(new Date()).build();
        User update = User.builder().id(1L).tenantId("pb").name("new").roles(new HashSet<>(Set.of(oldRole)))
                .permanentAddress(Address.builder().type(AddressType.PERMANENT).address("a").city("c").pinCode("1").build())
                .correspondenceAddress(Address.builder().type(AddressType.CORRESPONDENCE).address("a").city("c").pinCode("1").build())
                .photo("http://cdn/photo").build();
        userRepository.update(update, oldUser, 99L, "uuid");
        verify(auditRepository).auditUser(oldUser, 99L, "uuid");
        verify(addressRepository).update(any(), eq(1L), eq("pb"));
    }

    @Test void update_digilocker_softAddress_and_roles() {
        ReflectionTestUtils.setField(userRepository, "addressSoftUpdateFlag", true);
        User oldUser = User.builder().id(1L).username("u").tenantId("pb").type(UserType.CITIZEN)
                .roles(new HashSet<>()).password("p").mobileNumber("1").dob(new Date()).build();
        User soft = User.builder().id(1L).tenantId("pb")
                .permanentAddress(Address.builder().type(AddressType.PERMANENT).address("a").city("c").pinCode("1").build()).build();
        userRepository.update(soft, oldUser, 1L, "uuid");
        verify(addressRepository).updateExistingAddressesV2(any(), eq(1L), eq("pb"));

        Role newRole = Role.builder().code("EMPLOYEE").tenantId("pb").build();
        when(roleRepository.findRolesByCode(any(), any())).thenReturn(Set.of(
                Role.builder().code("EMPLOYEE").name("Employee").description("d").tenantId("pb").build()));
        User roleUpdate = User.builder().tenantId("pb").roles(new HashSet<>(Set.of(newRole))).build();
        oldUser.setRoles(new HashSet<>(Set.of(Role.builder().code("CITIZEN").tenantId("pb").build())));
        userRepository.update(roleUpdate, oldUser, 1L, "uuid");
    }


    @Test void update_digilocker_skipsAudit() {
        User oldUser = User.builder().id(1L).username("u").tenantId("pb").type(UserType.CITIZEN)
                .roles(new HashSet<>()).password("p").mobileNumber("1").dob(new Date()).build();
        userRepository.update(User.builder().digilockerRegistration(true).digilockerid("dl").build(), oldUser, 1L, "uuid");
        verify(auditRepository, never()).auditUser(any(), anyLong(), anyString());
    }

    @Test void failedLoginAttempts_and_v2Apis() {
        FailedLoginAttempt attempt = new FailedLoginAttempt("u", "1.1.1.1", 1L, true);
        when(namedParameterJdbcTemplate.query(anyString(), anyMap(), any(BeanPropertyRowMapper.class))).thenReturn(List.of(attempt));
        assertSame(attempt, userRepository.insertFailedLoginAttempt(attempt));
        userRepository.resetFailedLoginAttemptsForUser("u");
        userRepository.fetchFailedLoginAttemptsByUser("u");

        when(jdbcTemplate.query(anyString(), any(Object[].class), eq(userResultSetExtractorV2))).thenReturn(Collections.emptyList());
        userRepository.findAllV2(UserSearchCriteria.builder().tenantId("pb").build());

        Role role = Role.builder().code("CITIZEN").tenantId("pb").build();
        when(roleRepository.findRolesByCode(any(), any())).thenReturn(Set.of(
                Role.builder().code("CITIZEN").name("Citizen").description("d").tenantId("pb").build()));
        User v2 = User.builder().tenantId("pb").username("x").roles(new HashSet<>(Set.of(role)))
                .addresses(new HashSet<>(Set.of(Address.builder().type(AddressType.OTHER).address("a").city("c").pinCode("1").build())))
                .loggedInUserId(1L).build();
        userRepository.createWithAddressV2(v2);

        User oldUser = User.builder().id(1L).username("u").tenantId("pb").type(UserType.CITIZEN)
                .roles(new HashSet<>(Set.of(role))).password("p").mobileNumber("1").dob(new Date()).build();
        User update = User.builder().tenantId("pb").roles(new HashSet<>(Set.of(Role.builder().code("EMPLOYEE").tenantId("pb").build()))).gender(Gender.OTHERS).build();
        when(roleRepository.findRolesByCode(any(), any())).thenReturn(Set.of(
                Role.builder().code("EMPLOYEE").name("Employee").description("d").tenantId("pb").build()));
        userRepository.updateV2(update, oldUser, 1L, "uuid");

        when(namedParameterJdbcTemplate.queryForObject(anyString(), any(SqlParameterSource.class), eq(Long.class))).thenReturn(7L, null);
        assertEquals(7L, userRepository.getUserIdByUuid("uuid"));
        assertThrows(IllegalStateException.class, () -> userRepository.getUserIdByUuid("missing"));
    }

    @Test void create_throwsWhenRoleInvalid() {
        when(roleRepository.findRolesByCode(any(), any())).thenReturn(Collections.emptySet());
        User toCreate = User.builder().tenantId("pb.c")
                .roles(new HashSet<>(Set.of(Role.builder().code("BAD").build()))).build();
        assertThrows(CustomException.class, () -> userRepository.create(toCreate));
    }

    @Test void getNextSequenceThrowsWhenJdbcReturnsNull() {
        when(jdbcTemplate.queryForObject(eq(UserTypeQueryBuilder.SELECT_NEXT_SEQUENCE_USER), eq(Long.class))).thenReturn(null);
        assertThrows(IllegalStateException.class, () -> userRepository.create(
                User.builder().tenantId("pb").username("u").roles(new HashSet<>()).build()));
    }

    @Test void remainingBranchCoverage() {
        User unknownRoleUser = User.builder().id(1L).tenantId("pb.amritsar").uuid("u1")
                .roles(new HashSet<>(Set.of(Role.builder().code("UNKNOWN").build()))).build();
        when(jdbcTemplate.query(anyString(), any(Object[].class), eq(userResultSetExtractor)))
                .thenReturn(List.of(unknownRoleUser), List.of(User.builder().id(2L).tenantId("pb").uuid("u2").roles(null).build()));
        when(roleRepository.findRolesByCode(any(), eq("pb"))).thenReturn(Set.of(
                Role.builder().code("CITIZEN").name("Citizen").description("d").tenantId("pb").build()));
        userRepository.findAll(UserSearchCriteria.builder().tenantId("pb.amritsar").build());
        userRepository.findAll(UserSearchCriteria.builder().tenantId("pb").build());

        Role roleNoTenant = Role.builder().code("CITIZEN").build();
        when(roleRepository.findRolesByCode(any(), any())).thenReturn(Set.of(
                Role.builder().code("CITIZEN").name("C").description("d").tenantId("pb").build()));
        userRepository.create(User.builder().tenantId("pb.amritsar").username("nt").type(UserType.CITIZEN)
                .roles(new HashSet<>(Set.of(roleNoTenant))).loggedInUserId(3L).build());

        when(jdbcTemplate.queryForList(anyString(), any(Object[].class), eq(Long.class))).thenReturn(Collections.emptyList());
        userRepository.findAllV2(UserSearchCriteria.builder().tenantId("pb").roleCodes(List.of("R")).build());
        when(jdbcTemplate.queryForList(anyString(), any(Object[].class), eq(Long.class))).thenReturn(List.of(1L));
        when(jdbcTemplate.query(anyString(), any(Object[].class), eq(userResultSetExtractor))).thenReturn(Collections.emptyList());
        userRepository.findAll(UserSearchCriteria.builder().tenantId("pb").roleCodes(List.of("R")).id(List.of(99L)).build());

        Role role = Role.builder().code("CITIZEN").tenantId("pb").build();
        User oldUser = User.builder().id(1L).username("u").tenantId("pb").type(UserType.CITIZEN)
                .roles(new HashSet<>(Set.of(role))).password("pwd").mobileNumber("9").dob(new Date())
                .bloodGroup(BloodGroup.B_POSITIVE).photo("stored").passwordExpiryDate(new Date()).build();
        User sparse = User.builder().tenantId("pb").roles(new HashSet<>(Set.of(role))).gender(Gender.TRANSGENDER).build();
        userRepository.update(sparse, oldUser, 1L, "uuid");
        userRepository.findUsersWithRole(UserSearchCriteria.builder().tenantId("pb").roleCodes(List.of("CITIZEN")).build());
    }

    @Test void addressMandatoryFlag_genders_andRoleFilter() {
        ReflectionTestUtils.setField(userRepository, "addressMandatoryFieldsEnabled", true);
        Role role = Role.builder().code("CITIZEN").tenantId("pb").build();
        when(roleRepository.findRolesByCode(any(), any())).thenReturn(Set.of(
                Role.builder().code("CITIZEN").name("C").description("d").tenantId("pb").build()));
        userRepository.create(User.builder().tenantId("pb.amritsar").username("skip").type(UserType.CITIZEN)
                .roles(new HashSet<>(Set.of(role))).loggedInUserId(1L).gender(Gender.FEMALE)
                .correspondenceAddress(Address.builder().type(AddressType.CORRESPONDENCE).build())
                .permanentAddress(Address.builder().type(AddressType.PERMANENT).address("a").city("c").pinCode("1").build()).build());
        userRepository.create(User.builder().tenantId("pb").username("g").type(UserType.CITIZEN)
                .roles(new HashSet<>(Set.of(role))).loggedInUserId(1L).gender(Gender.MALE).build());
        userRepository.create(User.builder().tenantId("pb").username("o").type(UserType.CITIZEN)
                .roles(new HashSet<>(Set.of(role))).loggedInUserId(1L).gender(Gender.OTHERS).build());

        when(jdbcTemplate.queryForList(anyString(), any(Object[].class), eq(Long.class))).thenReturn(List.of(5L));
        when(jdbcTemplate.query(anyString(), any(Object[].class), eq(userResultSetExtractor))).thenReturn(Collections.emptyList());
        assertTrue(userRepository.findAll(UserSearchCriteria.builder().tenantId("pb").roleCodes(List.of("R")).id(List.of(99L)).build()).isEmpty());
    }

    @Test void updateBranches_andInvalidRole() {
        Role oldRole = Role.builder().code("CITIZEN").tenantId("pb").build();
        User oldUser = User.builder().id(1L).username("u").tenantId("pb").type(UserType.CITIZEN)
                .roles(new HashSet<>(Set.of(oldRole))).password("pwd").mobileNumber("9").dob(new Date())
                .accountLocked(false).accountLockedDate(1L).bloodGroup(BloodGroup.A_POSITIVE)
                .photo("stored").passwordExpiryDate(new Date()).build();
        when(roleRepository.findRolesByCode(any(), any())).thenReturn(Collections.emptySet());
        assertThrows(CustomException.class, () -> userRepository.update(User.builder().tenantId("pb")
                .roles(new HashSet<>(Set.of(Role.builder().code("UNKNOWN").tenantId("pb").build()))).build(), oldUser, 1L, "uuid"));
        when(roleRepository.findRolesByCode(any(), any())).thenReturn(Set.of(
                Role.builder().code("CITIZEN").name("C").description("d").tenantId("pb").build()));
        userRepository.update(User.builder().tenantId("pb").roles(new HashSet<>(Set.of(oldRole)))
                .photo("http://cdn/new").accountLocked(null).mobileNumber(null).password("").dob(null).type(null).build(), oldUser, 1L, "uuid");
    }

    @Test
    void privateHelperBranches_genderBloodGroupAddress() {
        Role role = Role.builder().code("CITIZEN").tenantId("pb").build();
        when(roleRepository.findRolesByCode(any(), any())).thenReturn(Set.of(
                Role.builder().code("CITIZEN").name("C").description("d").tenantId("pb").build()));
        ReflectionTestUtils.setField(userRepository, "addressMandatoryFieldsEnabled", true);
        userRepository.create(User.builder().tenantId("pb").username("emptyAddr").type(UserType.CITIZEN)
                .roles(new HashSet<>(Set.of(role))).loggedInUserId(1L)
                .correspondenceAddress(Address.builder().build())
                .permanentAddress(null).build());

        User oldUser = User.builder().id(1L).username("u").tenantId("pb").type(UserType.CITIZEN)
                .roles(new HashSet<>(Set.of(role))).password("p").mobileNumber("9").dob(new Date())
                .bloodGroup(BloodGroup.B_POSITIVE).gender(Gender.FEMALE).accountLocked(true).accountLockedDate(5L).build();
        userRepository.update(User.builder().tenantId("pb").roles(new HashSet<>(Set.of(role)))
                .gender(Gender.TRANSGENDER).bloodGroup(null).accountLocked(false).accountLockedDate(9L)
                .guardianRelation(GuardianRelation.MOTHER).build(), oldUser, 1L, "uuid");
        userRepository.update(User.builder().tenantId("pb").roles(new HashSet<>(Set.of(role)))
                .gender(Gender.OTHERS).bloodGroup(BloodGroup.AB_POSITIVE).build(), oldUser, 1L, "uuid");
        userRepository.update(User.builder().tenantId("pb").roles(new HashSet<>(Set.of(role)))
                .gender(null).bloodGroup(BloodGroup.O_POSITIVE).build(),
                oldUser.toBuilder().bloodGroup(null).build(), 1L, "uuid");

        assertEquals("null", ReflectionTestUtils.invokeMethod(userRepository, "addressTypeLabel", (Address) null));
        assertEquals(Integer.valueOf(0), ReflectionTestUtils.invokeMethod(UserRepository.class, "roleCount",
                User.builder().roles(null).build()));
    }

    @Test
    void reflectionHelpers_genderEnumPopulateAndRoleFilter() {
        assertEquals(Integer.valueOf(0), ReflectionTestUtils.invokeMethod(UserRepository.class, "genderToDbValue",
                new Object[]{null}));
        assertEquals(Integer.valueOf(1), ReflectionTestUtils.invokeMethod(UserRepository.class, "genderToDbValue", Gender.FEMALE));
        assertEquals(Integer.valueOf(2), ReflectionTestUtils.invokeMethod(UserRepository.class, "genderToDbValue", Gender.MALE));
        assertEquals(Integer.valueOf(3), ReflectionTestUtils.invokeMethod(UserRepository.class, "genderToDbValue", Gender.OTHERS));
        assertEquals(Integer.valueOf(4), ReflectionTestUtils.invokeMethod(UserRepository.class, "genderToDbValue", Gender.TRANSGENDER));

        java.util.Map<String, Object> enums = new java.util.HashMap<>();
        ReflectionTestUtils.invokeMethod(UserRepository.class, "putEnumAsString", enums, "k",
                null, UserType.values());
        assertEquals("", enums.get("k"));
        ReflectionTestUtils.invokeMethod(UserRepository.class, "putEnumAsString", enums, "k",
                UserType.CITIZEN, UserType.values());
        assertEquals(UserType.CITIZEN.toString(), enums.get("k"));

        java.util.Map<String, Object> update = new java.util.HashMap<>();
        User oldUser = User.builder().password("old").mobileNumber("9").dob(new Date()).type(UserType.CITIZEN)
                .photo("stored").passwordExpiryDate(new Date()).bloodGroup(BloodGroup.A_POSITIVE)
                .accountLocked(false).accountLockedDate(1L).build();
        User sparse = User.builder().active(true).photo("http://cdn/x").password("").accountLocked(null)
                .accountLockedDate(null).bloodGroup(null).dob(null).mobileNumber(null).type(null).build();
        ReflectionTestUtils.invokeMethod(userRepository, "populateStandardUserUpdateFields", update, sparse, oldUser, 9L);
        assertEquals("old", update.get("Password"));
        assertEquals("stored", update.get("Photo"));

        when(jdbcTemplate.query(anyString(), any(Object[].class), eq(userResultSetExtractor))).thenReturn(Collections.emptyList());
        UserSearchCriteria criteria = UserSearchCriteria.builder().tenantId("pb").roleCodes(List.of("R")).id(List.of(1L, 2L)).build();
        when(jdbcTemplate.queryForList(anyString(), any(Object[].class), eq(Long.class))).thenReturn(List.of(2L));
        assertTrue(userRepository.findAll(criteria).isEmpty());

        UserSearchCriteria noOverlap = UserSearchCriteria.builder().tenantId("pb").roleCodes(List.of("R")).id(List.of(99L)).build();
        when(jdbcTemplate.queryForList(anyString(), any(Object[].class), eq(Long.class))).thenReturn(List.of(1L));
        assertTrue(userRepository.findAll(noOverlap).isEmpty());

        ReflectionTestUtils.setField(userRepository, "addressMandatoryFieldsEnabled", true);
        when(roleRepository.findRolesByCode(any(), any())).thenReturn(Set.of(
                Role.builder().code("CITIZEN").name("C").description("d").tenantId("pb").build()));
        Address emptyAddr = Address.builder().id(1L).build();
        userRepository.create(User.builder().tenantId("pb").username("addr").type(UserType.CITIZEN)
                .roles(new HashSet<>(Set.of(Role.builder().code("CITIZEN").tenantId("pb").build())))
                .loggedInUserId(1L).correspondenceAddress(emptyAddr).build());
    }

    @Test
    void nullAddressHelpers_enrichRolesAndInvalidEnumPut() {
        assertNull(ReflectionTestUtils.invokeMethod(userRepository, "saveAddress", null, 1L, "pb"));
        assertNull(ReflectionTestUtils.invokeMethod(userRepository, "saveAddressV2", null, 1L, "pb"));

        User nullRoles = User.builder().id(3L).uuid("nr").tenantId("pb").roles(null).build();
        ReflectionTestUtils.invokeMethod(userRepository, "enrichRoles", List.of(nullRoles));

        java.util.Map<String, Object> invalidEnumMap = new java.util.HashMap<>();
        ReflectionTestUtils.invokeMethod(UserRepository.class, "putEnumAsString", invalidEnumMap, "bg",
                BloodGroup.A_POSITIVE, new BloodGroup[] {BloodGroup.B_POSITIVE});
        assertEquals("", invalidEnumMap.get("bg"));

        ReflectionTestUtils.setField(userRepository, "addressMandatoryFieldsEnabled", true);
        Role role = Role.builder().code("CITIZEN").tenantId("pb").build();
        when(roleRepository.findRolesByCode(any(), any())).thenReturn(Set.of(
                Role.builder().code("CITIZEN").name("C").description("d").tenantId("pb").build()));
        userRepository.createWithAddressV2(User.builder().tenantId("pb").username("skipV2").type(UserType.CITIZEN)
                .roles(new HashSet<>(Set.of(role))).loggedInUserId(1L)
                .addresses(new HashSet<>(Set.of(Address.builder().type(AddressType.OTHER).build()))).build());
    }

    @Test
    void genderToDbValue_defaultBranch() {
        assertEquals(0, (int) ReflectionTestUtils.invokeMethod(UserRepository.class, "genderToDbValue",
                new Object[]{null}));
    }

    @Test
    void roleFilterOverlapAndNullRolesEnrich() {
        User nullRolesUser = User.builder().id(5L).uuid("nr").tenantId("pb").roles(null).build();
        ReflectionTestUtils.invokeMethod(userRepository, "enrichRoles", List.of(nullRolesUser));

        when(jdbcTemplate.queryForList(anyString(), any(Object[].class), eq(Long.class))).thenReturn(List.of(2L));
        when(jdbcTemplate.query(anyString(), any(Object[].class), eq(userResultSetExtractor)))
                .thenReturn(Collections.emptyList());
        UserSearchCriteria overlap = UserSearchCriteria.builder().tenantId("pb").roleCodes(List.of("R"))
                .id(List.of(1L, 2L)).build();
        assertDoesNotThrow(() -> userRepository.findAll(overlap));
    }

    @Test
    void findAll_roleFilter_intersectsIdsAndQueries() {
        User nullRolesUser = User.builder().id(9L).uuid("n").tenantId("pb").roles(null).build();
        when(jdbcTemplate.queryForList(anyString(), any(Object[].class), eq(Long.class))).thenReturn(List.of(2L));
        when(jdbcTemplate.query(anyString(), any(Object[].class), eq(userResultSetExtractor)))
                .thenReturn(List.of(nullRolesUser));
        UserSearchCriteria criteria = UserSearchCriteria.builder().tenantId("pb").roleCodes(List.of("ADMIN"))
                .id(List.of(1L, 2L)).build();
        assertEquals(1, userRepository.findAll(criteria).size());
        assertEquals(Integer.valueOf(0), ReflectionTestUtils.invokeMethod(UserRepository.class, "roleCount", nullRolesUser));
    }

    @Test
    void updateV2_skipsRolesWhenUnchanged() {
        Role role = Role.builder().code("CITIZEN").tenantId("pb").build();
        User oldUser = User.builder().id(1L).username("u").tenantId("pb").type(UserType.CITIZEN)
                .roles(new HashSet<>(Set.of(role))).password("p").mobileNumber("1").dob(new Date()).build();
        User sameRoles = User.builder().tenantId("pb").roles(new HashSet<>(Set.of(role))).build();
        userRepository.updateV2(sameRoles, oldUser, 1L, "uuid");
        verify(roleRepository, never()).findRolesByCode(any(), any());
    }

}
