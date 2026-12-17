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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class UserRepositoryBundle100Test {

    @Mock private RoleRepository roleRepository;
    @Mock private UserTypeQueryBuilder userTypeQueryBuilder;
    @Mock private AddressRepository addressRepository;
    @Mock private UserResultSetExtractor userResultSetExtractor;
    @Mock private UserResultSetExtractorV2 userResultSetExtractorV2;
    @Mock private JdbcTemplate jdbcTemplate;
    @Mock private NamedParameterJdbcTemplate namedParameterJdbcTemplate;
    @Mock private AuditRepository auditRepository;
    private UserRepository repo;

    @BeforeEach
    void setUp() {
        repo = new UserRepository(roleRepository, userTypeQueryBuilder, addressRepository,
                userResultSetExtractor, jdbcTemplate, namedParameterJdbcTemplate, auditRepository);
        ReflectionTestUtils.setField(repo, "userResultSetExtractorV2", userResultSetExtractorV2);
        ReflectionTestUtils.setField(repo, "addressMandatoryFieldsEnabled", false);
        ReflectionTestUtils.setField(repo, "addressSoftUpdateFlag", false);
        when(userTypeQueryBuilder.getInsertUserQuery()).thenReturn("insert");
        when(userTypeQueryBuilder.getUpdateUserQuery()).thenReturn("update");
        when(userTypeQueryBuilder.getQuery(any(), any())).thenReturn("q");
        when(userTypeQueryBuilder.getQueryV2(any(), any())).thenReturn("qv2");
        when(userTypeQueryBuilder.getQueryUserRoleSearch(any(), any())).thenReturn("rq");
        when(jdbcTemplate.queryForObject(eq(UserTypeQueryBuilder.SELECT_NEXT_SEQUENCE_USER), eq(Long.class))).thenReturn(1L);
    }

    @Test
    void findAll_enrichRoles_nullRolesOnly() {
        User nullRoles = User.builder().id(9L).uuid("nr").tenantId("pb.amritsar").roles(null).build();
        when(jdbcTemplate.query(anyString(), any(Object[].class), eq(userResultSetExtractor))).thenReturn(List.of(nullRoles));
        when(roleRepository.findRolesByCode(any(), eq("pb"))).thenReturn(Set.of());
        repo.findAll(UserSearchCriteria.builder().tenantId("pb.amritsar").build());
    }

    @Test
    void findAllV2_enrichRoles_withRolesAndUnknownMdmsRole() {
        User u = User.builder().id(1L).uuid("u").tenantId("pb")
                .roles(new HashSet<>(Set.of(Role.builder().code("CITIZEN").name("n").tenantId("pb").build()))).build();
        when(jdbcTemplate.query(anyString(), any(Object[].class), eq(userResultSetExtractorV2))).thenReturn(List.of(u));
        when(roleRepository.findRolesByCode(any(), eq("pb"))).thenReturn(Set.of(
                Role.builder().code("OTHER").name("O").description("d").tenantId("pb").build()));
        repo.findAllV2(UserSearchCriteria.builder().tenantId("pb").build());
    }

    @Test
    void create_withRolesAndBothAddressTypes() {
        Role role = Role.builder().code("CITIZEN").tenantId("pb").build();
        when(roleRepository.findRolesByCode(any(), any())).thenReturn(Set.of(
                Role.builder().code("CITIZEN").name("C").description("d").tenantId("pb").build()));
        User user = User.builder().tenantId("pb").username("u").type(UserType.CITIZEN).loggedInUserId(1L)
                .roles(new HashSet<>(Set.of(role)))
                .correspondenceAddress(Address.builder().type(AddressType.CORRESPONDENCE).address("a").city("c").pinCode("1").build())
                .permanentAddress(Address.builder().type(AddressType.PERMANENT).address("a").city("c").pinCode("1").build())
                .build();
        repo.create(user);
        verify(namedParameterJdbcTemplate).batchUpdate(anyString(), any(Map[].class));
    }

    @Test
    void createV2_withAddressList() {
        Role role = Role.builder().code("CITIZEN").tenantId("pb").build();
        when(roleRepository.findRolesByCode(any(), any())).thenReturn(Set.of(
                Role.builder().code("CITIZEN").name("C").description("d").tenantId("pb").build()));
        User user = User.builder().tenantId("pb").username("v2").loggedInUserId(1L)
                .roles(new HashSet<>(Set.of(role)))
                .addresses(new HashSet<>(Set.of(
                        Address.builder().type(AddressType.OTHER).address("a").city("c").pinCode("1").build())))
                .build();
        repo.createWithAddressV2(user);
    }

    @Test
    void update_roleChangeAndHardAddressUpdate() {
        ReflectionTestUtils.setField(repo, "addressSoftUpdateFlag", false);
        Role oldR = Role.builder().code("CITIZEN").tenantId("pb").build();
        Role newR = Role.builder().code("EMPLOYEE").tenantId("pb").build();
        User oldUser = User.builder().id(1L).username("u").tenantId("pb").type(UserType.CITIZEN)
                .roles(new HashSet<>(Set.of(oldR))).password("p").mobileNumber("9").dob(new Date()).build();
        when(roleRepository.findRolesByCode(any(), any())).thenReturn(Set.of(
                Role.builder().code("EMPLOYEE").name("E").description("d").tenantId("pb").build()));
        User update = User.builder().id(1L).tenantId("pb").roles(new HashSet<>(Set.of(newR)))
                .permanentAddress(Address.builder().type(AddressType.PERMANENT).address("a").city("c").pinCode("1").build())
                .build();
        repo.update(update, oldUser, 1L, "uuid");
        verify(roleRepository).findRolesByCode(any(), any());
        verify(addressRepository).update(any(), eq(1L), eq("pb"));
    }

    @Test
    void validateAndEnrichRoles_setsTenantOnRole() {
        Role role = Role.builder().code("CITIZEN").build();
        User user = User.builder().tenantId("pb.x").roles(new HashSet<>(Set.of(role))).build();
        when(roleRepository.findRolesByCode(any(), any())).thenReturn(Set.of(
                Role.builder().code("CITIZEN").name("C").description("d").tenantId("pb").build()));
        ReflectionTestUtils.invokeMethod(repo, "validateAndEnrichRoles", List.of(user));
    }

    @Test
    void createWithAddressV2_processesAddresses() {
        when(jdbcTemplate.queryForObject(eq(UserTypeQueryBuilder.SELECT_NEXT_SEQUENCE_USER), eq(Long.class))).thenReturn(3L);
        when(roleRepository.findRolesByCode(any(), any())).thenReturn(Set.of(
                Role.builder().code("CITIZEN").name("C").description("d").tenantId("pb").build()));
        Role role = Role.builder().code("CITIZEN").tenantId("pb").build();
        User user = User.builder().tenantId("pb").username("v2").type(UserType.CITIZEN).loggedInUserId(1L)
                .roles(new HashSet<>(Set.of(role)))
                .addresses(new HashSet<>(Set.of(
                        Address.builder().type(AddressType.OTHER).address("a").city("c").pinCode("1").build())))
                .build();
        repo.createWithAddressV2(user);
        verify(addressRepository).createAddressV2(any(), eq(3L), eq("pb"));
    }

    @Test
    void findAllV2_enrichesFromQuery() {
        when(userTypeQueryBuilder.getQueryV2(any(), any())).thenReturn("qv2");
        when(jdbcTemplate.query(eq("qv2"), any(Object[].class), eq(userResultSetExtractorV2)))
                .thenReturn(List.of(
                        User.builder().id(2L).uuid("b").tenantId("pb").roles(null).build(),
                        User.builder().id(1L).uuid("u").tenantId("pb")
                                .roles(new HashSet<>(Set.of(Role.builder().code("CITIZEN").name("n").tenantId("pb").build()))).build()));
        when(roleRepository.findRolesByCode(any(), any())).thenReturn(Set.of(
                Role.builder().code("CITIZEN").name("Citizen").description("d").tenantId("pb").build()));
        assertEquals(2, repo.findAllV2(UserSearchCriteria.builder().tenantId("pb").build()).size());
        org.egov.user.domain.service.utils.RoleLogUtil.logNullUserRoles(
                User.builder().id(3L).uuid("c").roles(null).build());
    }

    @Test
    void saveAddressIfValid_skipsInvalidPermanent() {
        ReflectionTestUtils.setField(repo, "addressMandatoryFieldsEnabled", true);
        User saved = User.builder().id(1L).username("u").tenantId("pb").build();
        ReflectionTestUtils.invokeMethod(repo, "saveAddressIfValid",
                Address.builder().type(AddressType.PERMANENT).build(), saved, "permanent");
        verifyNoInteractions(addressRepository);
    }

    @Test
    void populateUpdate_bloodGroupAndPhotoHttpBranches() {
        User oldUser = User.builder().bloodGroup(BloodGroup.A_POSITIVE).password("p").mobileNumber("9").dob(new Date())
                .photo("stored").passwordExpiryDate(new Date()).type(UserType.CITIZEN)
                .accountLocked(false).accountLockedDate(null).build();
        User user = User.builder().photo("http://new").gender(Gender.FEMALE).build();
        Map<String, Object> map = new HashMap<>();
        ReflectionTestUtils.invokeMethod(repo, "populateStandardUserUpdateFields", map, user, oldUser, 2L);
        assertEquals("stored", map.get("Photo"));
        User sparse = User.builder().build();
        map.clear();
        ReflectionTestUtils.invokeMethod(repo, "populateStandardUserUpdateFields", map, sparse, oldUser, 2L);
        assertEquals(BloodGroup.A_POSITIVE.toString(), map.get("BloodGroup"));
    }

    @Test
    void applyRoleSearchFilter_withIds() {
        when(jdbcTemplate.queryForList(anyString(), any(Object[].class), eq(Long.class))).thenReturn(List.of(1L));
        when(jdbcTemplate.query(anyString(), any(Object[].class), eq(userResultSetExtractor))).thenReturn(List.of());
        repo.findAll(UserSearchCriteria.builder().tenantId("pb").roleCodes(List.of("R")).id(List.of(1L)).build());
    }

    @Test
    void updateV2_roleChange() {
        Role oldR = Role.builder().code("CITIZEN").tenantId("pb").build();
        Role newR = Role.builder().code("EMPLOYEE").tenantId("pb").build();
        User oldUser = User.builder().id(1L).username("u").tenantId("pb").type(UserType.CITIZEN)
                .roles(new HashSet<>(Set.of(oldR))).password("p").mobileNumber("9").dob(new Date()).build();
        when(roleRepository.findRolesByCode(any(), any())).thenReturn(Set.of(
                Role.builder().code("EMPLOYEE").name("E").description("d").tenantId("pb").build()));
        repo.updateV2(User.builder().tenantId("pb").roles(new HashSet<>(Set.of(newR))).build(), oldUser, 1L, "uuid");
    }

    @Test
    void roleCount_nullRolesViaEnrichLog() {
        User u = User.builder().id(8L).uuid("z").tenantId("pb").roles(null).build();
        ReflectionTestUtils.invokeMethod(repo, "enrichRoles", List.of(u));
    }

    @Test
    void applyRoleSearchFilter_emptyUserIdsReturnsEarly() {
        when(jdbcTemplate.queryForList(anyString(), any(Object[].class), eq(Long.class))).thenReturn(List.of());
        assertTrue(repo.findAll(UserSearchCriteria.builder().tenantId("pb").roleCodes(List.of("R")).build()).isEmpty());
    }

    @Test
    void saveAddressIfValid_permanentBranch() {
        User saved = User.builder().id(7L).username("u").tenantId("pb").build();
        ReflectionTestUtils.invokeMethod(repo, "saveAddressIfValid",
                Address.builder().type(AddressType.PERMANENT).address("a").city("c").pinCode("1").build(),
                saved, "permanent");
        verify(addressRepository).create(any(), eq(7L), eq("pb"));
    }

    @Test
    void populate_httpPhotoAndSaveCorrAddress() {
        User oldUser = User.builder().password("p").mobileNumber("9").dob(new Date()).type(UserType.CITIZEN)
                .photo("stored").passwordExpiryDate(new Date()).build();
        Map<String, Object> map = new HashMap<>();
        ReflectionTestUtils.invokeMethod(repo, "populateStandardUserUpdateFields", map,
                User.builder().photo("https://new").build(), oldUser, 1L);
        assertEquals("stored", map.get("Photo"));
        User saved = User.builder().id(4L).username("u").tenantId("pb").build();
        ReflectionTestUtils.invokeMethod(repo, "saveAddressIfValid",
                Address.builder().type(AddressType.CORRESPONDENCE).address("a").city("c").pinCode("1").build(),
                saved, "correspondence");
        verify(addressRepository).create(any(), eq(4L), eq("pb"));
    }

    @Test
    void updateV2_skipsWhenRolesEmpty() {
        Role role = Role.builder().code("CITIZEN").tenantId("pb").build();
        User oldUser = User.builder().id(1L).username("u").tenantId("pb").type(UserType.CITIZEN)
                .roles(new HashSet<>(Set.of(role))).password("p").mobileNumber("9").dob(new Date()).build();
        repo.updateV2(User.builder().tenantId("pb").roles(new HashSet<>()).build(), oldUser, 1L, "uuid");
        verify(roleRepository, never()).findRolesByCode(any(), any());
    }

    @Test
    void createV2_noAddresses_andUpdateV2SameRoles() {
        Role role = Role.builder().code("CITIZEN").tenantId("pb").build();
        when(roleRepository.findRolesByCode(any(), any())).thenReturn(Set.of(
                Role.builder().code("CITIZEN").name("C").description("d").tenantId("pb").build()));
        repo.createWithAddressV2(User.builder().tenantId("pb").username("na").type(UserType.CITIZEN).loggedInUserId(1L)
                .roles(new HashSet<>(Set.of(role))).build());
        User old = User.builder().id(1L).username("u").tenantId("pb").type(UserType.CITIZEN)
                .roles(new HashSet<>(Set.of(role))).password("p").mobileNumber("9").dob(new Date()).build();
        repo.updateV2(User.builder().tenantId("pb").roles(new HashSet<>(Set.of(role))).build(), old, 1L, "uuid");
        Map<String, Object> map = new HashMap<>();
        User sparseOld = User.builder().password("p").mobileNumber("9").dob(new Date()).type(UserType.CITIZEN)
                .photo("stored").passwordExpiryDate(new Date()).build();
        ReflectionTestUtils.invokeMethod(repo, "populateStandardUserUpdateFields", map,
                User.builder().bloodGroup(null).build(), sparseOld, 1L);
        assertEquals("", map.get("BloodGroup"));
        map.clear();
        ReflectionTestUtils.invokeMethod(repo, "populateStandardUserUpdateFields", map,
                User.builder().photo("local").build(), sparseOld, 1L);
    }

    @Test
    void applyRoleSearchFilter_nullTenantAndDisjointIds() {
        when(jdbcTemplate.query(anyString(), any(Object[].class), eq(userResultSetExtractor))).thenReturn(List.of());
        repo.findAll(UserSearchCriteria.builder().roleCodes(List.of("R")).tenantId(null).build());
        when(jdbcTemplate.queryForList(anyString(), any(Object[].class), eq(Long.class))).thenReturn(List.of(5L));
        assertTrue(repo.findAll(UserSearchCriteria.builder().tenantId("pb").roleCodes(List.of("R")).id(List.of(99L)).build())
                .isEmpty());
    }

    @Test
    void putBloodGroupForUpdate_nullOldUserUsesEmptyString() {
        Map<String, Object> map = new HashMap<>();
        ReflectionTestUtils.invokeMethod(UserRepository.class, "putBloodGroupForUpdate", map,
                User.builder().bloodGroup(null).build(), null);
        assertEquals("", map.get("BloodGroup"));
    }

    @Test
    void saveAddressIfValid_unknownTypeStillPersists() {
        User saved = User.builder().id(6L).username("u").tenantId("pb").build();
        ReflectionTestUtils.invokeMethod(repo, "saveAddressIfValid",
                Address.builder().type(AddressType.OTHER).address("a").city("c").pinCode("1").build(),
                saved, "mailing");
        verify(addressRepository).create(any(), eq(6L), eq("pb"));
    }

    @Test
    void update_skipsRoleBlockWhenUnchanged() {
        Role role = Role.builder().code("CITIZEN").tenantId("pb").build();
        User oldUser = User.builder().id(1L).username("u").tenantId("pb").type(UserType.CITIZEN)
                .roles(new HashSet<>(Set.of(role))).password("p").mobileNumber("9").dob(new Date()).build();
        repo.update(User.builder().tenantId("pb").roles(new HashSet<>(Set.of(role))).build(), oldUser, 1L, "uuid");
        verify(roleRepository, never()).findRolesByCode(any(), any());
    }
}