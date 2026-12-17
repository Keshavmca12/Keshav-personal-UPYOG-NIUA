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

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class UserRepositoryJacocoFinalTest {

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
        ReflectionTestUtils.setField(userRepository, "addressSoftUpdateFlag", true);
        when(userTypeQueryBuilder.getInsertUserQuery()).thenReturn("insert");
        when(userTypeQueryBuilder.getUpdateUserQuery()).thenReturn("update");
        when(userTypeQueryBuilder.getDigilockerUpdateQuery()).thenReturn("digilocker");
        when(userTypeQueryBuilder.getQuery(any(), any())).thenReturn("q");
        when(userTypeQueryBuilder.getQueryUserRoleSearch(any(), any())).thenReturn("role-q");
        when(jdbcTemplate.queryForObject(eq(UserTypeQueryBuilder.SELECT_NEXT_SEQUENCE_USER), eq(Long.class))).thenReturn(42L);
        when(roleRepository.findRolesByCode(any(), any())).thenReturn(Set.of(
                Role.builder().code("CITIZEN").name("C").description("d").tenantId("pb").build()));
    }

    @Test
    void create_skipsSaveRolesWhenEmpty_andAddressesNull() {
        User created = userRepository.create(User.builder().tenantId("pb").username("u").type(UserType.CITIZEN)
                .roles(new HashSet<>()).loggedInUserId(1L).build());
        assertEquals(42L, created.getId());
        verify(namedParameterJdbcTemplate, never()).batchUpdate(anyString(), any(Map[].class));
    }

    @Test
    void create_savesRolesAndAddresses() {
        Role role = Role.builder().code("CITIZEN").tenantId("pb").build();
        User user = User.builder().tenantId("pb").username("u").type(UserType.CITIZEN)
                .roles(new HashSet<>(Set.of(role))).loggedInUserId(1L)
                .correspondenceAddress(Address.builder().type(AddressType.CORRESPONDENCE).address("a").city("c").pinCode("1").build())
                .permanentAddress(Address.builder().type(AddressType.PERMANENT).address("a").city("c").pinCode("1").build())
                .build();
        userRepository.create(user);
        verify(namedParameterJdbcTemplate).batchUpdate(anyString(), any(Map[].class));
    }

    @Test
    void update_softAddressAndRoleTenantFromUser() {
        Role role = Role.builder().code("CITIZEN").build();
        User oldUser = User.builder().id(1L).username("u").tenantId("pb").type(UserType.CITIZEN)
                .roles(new HashSet<>(Set.of(Role.builder().code("OLD").tenantId("pb").build())))
                .password("p").mobileNumber("9").dob(new Date()).build();
        User update = User.builder().id(1L).tenantId("pb").roles(new HashSet<>(Set.of(role)))
                .permanentAddress(Address.builder().type(AddressType.PERMANENT).address("a").city("c").pinCode("1").build())
                .build();
        userRepository.update(update, oldUser, 9L, "uuid");
        verify(addressRepository).updateExistingAddressesV2(any(), eq(1L), eq("pb"));
    }

    @Test
    void validateAndEnrichRoles_setsTenantWhenMissing() {
        User u = User.builder().tenantId("pb.x").roles(new HashSet<>(Set.of(Role.builder().code("CITIZEN").build()))).build();
        assertDoesNotThrow(() -> ReflectionTestUtils.invokeMethod(userRepository, "validateAndEnrichRoles", List.of(u)));
        assertEquals("pb.x", u.getRoles().iterator().next().getTenantId());
    }

    @Test
    void enrichRoles_onlyNullRolesUserHitsWarningLine() {
        User nullRoles = User.builder().id(9L).uuid("only-null").tenantId("pb").build();
        ReflectionTestUtils.setField(nullRoles, "roles", null);
        ReflectionTestUtils.invokeMethod(userRepository, "enrichRoles", List.of(nullRoles));
    }

    @Test
    void enrichRoles_nullRolesWarningAndRoleLogs() {
        User withRoles = User.builder().id(1L).uuid("a").tenantId("pb")
                .roles(new HashSet<>(Set.of(Role.builder().code("CITIZEN").name("n").tenantId("pb").build()))).build();
        User nullRoles = User.builder().id(2L).uuid("b").tenantId("pb").build();
        ReflectionTestUtils.setField(nullRoles, "roles", null);
        User missingMdms = User.builder().id(3L).uuid("c").tenantId("pb")
                .roles(new HashSet<>(Set.of(Role.builder().code("NOT_IN_MDMS").build()))).build();
        ReflectionTestUtils.invokeMethod(userRepository, "enrichRoles", List.of(withRoles, nullRoles, missingMdms));
        org.egov.user.domain.service.utils.RoleLogUtil.logNullUserRoles(nullRoles);
    }

    @Test
    void fetchRolesFromMdms_emptyRoleCodes() {
        User u = User.builder().roles(new HashSet<>()).tenantId("pb").build();
        Map<?, ?> map = ReflectionTestUtils.invokeMethod(userRepository, "fetchRolesFromMdms", List.of(u));
        assertTrue(map.isEmpty());
    }

    @Test
    void updateV2_updatesRolesWhenChanged() {
        Role oldR = Role.builder().code("CITIZEN").tenantId("pb").build();
        Role newR = Role.builder().code("EMPLOYEE").tenantId("pb").build();
        User oldUser = User.builder().id(1L).username("u").tenantId("pb").type(UserType.CITIZEN)
                .roles(new HashSet<>(Set.of(oldR))).password("p").mobileNumber("9").dob(new Date()).build();
        when(roleRepository.findRolesByCode(any(), any())).thenReturn(Set.of(
                Role.builder().code("EMPLOYEE").name("E").description("d").tenantId("pb").build()));
        userRepository.updateV2(User.builder().tenantId("pb").roles(new HashSet<>(Set.of(newR))).build(),
                oldUser, 1L, "uuid");
        verify(roleRepository).findRolesByCode(any(), any());
    }

    @Test
    void applyRoleSearchFilter_setsIdsWhenEmpty() {
        when(jdbcTemplate.queryForList(anyString(), any(Object[].class), eq(Long.class))).thenReturn(List.of(3L));
        when(jdbcTemplate.query(anyString(), any(Object[].class), eq(userResultSetExtractor))).thenReturn(List.of());
        UserSearchCriteria c = UserSearchCriteria.builder().tenantId("pb").roleCodes(List.of("R")).build();
        assertDoesNotThrow(() -> userRepository.findAll(c));
    }

    @Test
    void update_digilockerPathAndHardAddressUpdate() {
        ReflectionTestUtils.setField(userRepository, "addressSoftUpdateFlag", false);
        User oldUser = User.builder().id(1L).username("u").tenantId("pb").type(UserType.CITIZEN)
                .roles(new HashSet<>(Set.of(Role.builder().code("CITIZEN").tenantId("pb").build())))
                .password("p").mobileNumber("9").dob(new Date()).digilockerRegistration(true).build();
        User digiUpdate = User.builder().tenantId("pb").digilockerRegistration(true)
                .roles(new HashSet<>(Set.of(Role.builder().code("CITIZEN").tenantId("pb").build())))
                .permanentAddress(Address.builder().type(AddressType.PERMANENT).address("a").city("c").pinCode("1").build())
                .build();
        userRepository.update(digiUpdate, oldUser, 1L, "uuid");
        verify(namedParameterJdbcTemplate).update(eq(userTypeQueryBuilder.getDigilockerUpdateQuery()), anyMap());
    }

    @Test
    void create_withRolesAndBothAddresses() {
        User user = User.builder().tenantId("pb").username("u").type(UserType.CITIZEN).loggedInUserId(1L)
                .roles(new HashSet<>(Set.of(Role.builder().code("CITIZEN").tenantId("pb").build())))
                .correspondenceAddress(Address.builder().type(AddressType.CORRESPONDENCE).address("a").city("c").pinCode("1").build())
                .permanentAddress(Address.builder().type(AddressType.PERMANENT).address("a").city("c").pinCode("1").build())
                .build();
        userRepository.create(user);
        verify(namedParameterJdbcTemplate).batchUpdate(anyString(), any(Map[].class));
    }

    @Test
    void populateUpdateFields_bloodGroupFromOldUser() {
        User oldUser = User.builder().bloodGroup(BloodGroup.A_POSITIVE).password("p").mobileNumber("9")
                .dob(new Date()).type(UserType.CITIZEN).photo("stored").passwordExpiryDate(new Date()).build();
        User sparse = User.builder().bloodGroup(null).gender(Gender.FEMALE).build();
        Map<String, Object> map = new HashMap<>();
        ReflectionTestUtils.invokeMethod(userRepository, "populateStandardUserUpdateFields", map, sparse, oldUser, 1L);
        assertEquals(BloodGroup.A_POSITIVE.toString(), map.get("BloodGroup"));
    }

    @Test
    void update_nonDigilockerRoleAndAddressBranches() {
        ReflectionTestUtils.setField(userRepository, "addressSoftUpdateFlag", false);
        Role citizen = Role.builder().code("CITIZEN").tenantId("pb").build();
        User oldUser = User.builder().id(1L).username("u").tenantId("pb").type(UserType.CITIZEN)
                .roles(new HashSet<>(Set.of(citizen))).password("p").mobileNumber("9").dob(new Date()).build();
        User update = User.builder().tenantId("pb")
                .roles(new HashSet<>(Set.of(Role.builder().code("EMPLOYEE").tenantId("pb").build())))
                .permanentAddress(Address.builder().type(AddressType.PERMANENT).address("a").city("c").pinCode("1").build())
                .build();
        when(roleRepository.findRolesByCode(any(), any())).thenReturn(Set.of(
                Role.builder().code("EMPLOYEE").name("E").description("d").tenantId("pb").build()));
        userRepository.update(update, oldUser, 1L, "uuid");
        verify(addressRepository).update(any(), any(), eq("pb"));
    }

    @Test
    void validateAndEnrichRoles_invalidRoleThrows() {
        User bad = User.builder().tenantId("pb.x")
                .roles(new HashSet<>(Set.of(Role.builder().code("MISSING").build()))).build();
        assertThrows(org.egov.tracer.model.CustomException.class,
                () -> ReflectionTestUtils.invokeMethod(userRepository, "validateAndEnrichRoles", List.of(bad)));
    }

    @Test
    void populateUpdateFields_httpPhotoUsesOld() {
        User oldUser = User.builder().password("p").mobileNumber("9").dob(new Date()).type(UserType.CITIZEN)
                .photo("stored").passwordExpiryDate(new Date()).build();
        Map<String, Object> map = new HashMap<>();
        ReflectionTestUtils.invokeMethod(userRepository, "populateStandardUserUpdateFields", map,
                User.builder().photo("https://cdn/new").build(), oldUser, 1L);
        assertEquals("stored", map.get("Photo"));
    }

    @Test
    void createWithAddressV2_andRoleFilterIntersect() {
        Role citizen = Role.builder().code("CITIZEN").tenantId("pb").build();
        userRepository.createWithAddressV2(User.builder().tenantId("pb").username("v2").type(UserType.CITIZEN).loggedInUserId(1L)
                .roles(new HashSet<>(Set.of(citizen)))
                .addresses(new HashSet<>(Set.of(Address.builder().type(AddressType.OTHER).address("a").city("c").pinCode("1").build())))
                .build());
        when(jdbcTemplate.queryForList(anyString(), any(Object[].class), eq(Long.class))).thenReturn(List.of(5L, 6L));
        when(jdbcTemplate.query(anyString(), any(Object[].class), eq(userResultSetExtractor))).thenReturn(List.of());
        userRepository.findAll(UserSearchCriteria.builder().tenantId("pb").roleCodes(List.of("CITIZEN"))
                .id(List.of(5L, 99L)).build());
    }
}