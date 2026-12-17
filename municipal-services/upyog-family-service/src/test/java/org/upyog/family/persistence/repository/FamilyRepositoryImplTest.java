package org.upyog.family.persistence.repository;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.egov.tracer.model.CustomException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataRetrievalFailureException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.upyog.family.config.FamilyConfiguration;
import org.upyog.family.domain.model.ExitReason;
import org.upyog.family.domain.model.FamilyStatus;
import org.upyog.family.domain.model.LineageActionType;
import org.upyog.family.domain.model.MemberStatus;
import org.upyog.family.persistence.builder.FamilyQueryBuilder;
import org.upyog.family.persistence.rowmapper.FamilyRowMapper;
import org.upyog.family.util.FamilyConstants;
import org.upyog.family.util.FamilyJsonConverter;
import org.upyog.family.web.contract.AuditDetails;
import org.upyog.family.web.contract.Family;
import org.upyog.family.web.contract.FamilyLineage;
import org.upyog.family.web.contract.FamilyMember;
import org.upyog.family.util.FamilyConstants;
import org.upyog.family.web.contract.FamilyAddressDetail;
import org.upyog.family.web.contract.FamilyDocument;
import org.upyog.family.web.contract.FamilySearchCriteria;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link FamilyRepositoryImpl} JDBC persistence and batch hydration paths.
 */
@ExtendWith(MockitoExtension.class)
class FamilyRepositoryImplTest {

    @Mock
    private JdbcTemplate jdbcTemplate;

    @Mock
    private FamilyRowMapper rowMapper;

    private FamilyQueryBuilder queryBuilder;
    private FamilyJsonConverter jsonConverter;
    private FamilyRepositoryImpl repository;

    @BeforeEach
    void setUp() {
        queryBuilder = new FamilyQueryBuilder(FamilyConfiguration.builder()
                .defaultLimit(10).maxLimit(100).defaultOffset(0).build());
        jsonConverter = new FamilyJsonConverter(new ObjectMapper());
        repository = new FamilyRepositoryImpl(jdbcTemplate, queryBuilder, rowMapper, jsonConverter);
    }

    @Test
    @DisplayName("save assigns UUID when id blank and inserts family, audit, and members")
    void save_PersistsFamilyAndMembers() {
        FamilyMember inactiveMember = FamilyMember.builder()
                .userUuid("user-2")
                .active(false)
                .build();
        Family family = Family.builder()
                .familyId("FAM-NEW")
                .tenantId("pg.citya")
                .headUserUuid("user-1")
                .category("GENERAL")
                .status(FamilyStatus.ACTIVE)
                .auditDetails(AuditDetails.builder().createdBy("actor").createdTime(1L).build())
                .members(List.of(
                        FamilyMember.builder().userUuid("user-1").isHead(true).relationshipWithHead("SELF").build(),
                        inactiveMember
                ))
                .build();

        Family saved = repository.save(family);

        assertNotNull(saved.getId());
        assertNotNull(saved.getMembers().get(0).getId());
        verify(jdbcTemplate).update(eq(FamilyQueryBuilder.INSERT_FAMILY_SQL), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any());
        verify(jdbcTemplate).update(eq(FamilyQueryBuilder.INSERT_FAMILY_AUDIT_SQL), eq("FAM-NEW"));
        verify(jdbcTemplate, times(2)).update(eq(FamilyQueryBuilder.INSERT_MEMBER_SQL),
                any(), any(), any(), any(), any(), any(), any(), any(), any(), any(),
                any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any());
    }

    @Test
    @DisplayName("update existing member when existsMember returns positive count")
    void update_UpdatesExistingMember() {
        when(jdbcTemplate.queryForObject(eq(FamilyQueryBuilder.EXISTS_MEMBER_SQL), eq(Integer.class), eq("mem-existing")))
                .thenReturn(1);

        FamilyMember member = FamilyMember.builder()
                .id("mem-existing")
                .memberId("MEM-1")
                .userUuid("user-1")
                .status(MemberStatus.EXITED)
                .exitReason(ExitReason.MARRIAGE)
                .auditDetails(AuditDetails.builder().lastModifiedBy("actor").lastModifiedTime(2L).build())
                .build();
        Family family = Family.builder()
                .familyId("FAM-1")
                .tenantId("pg.citya")
                .status(FamilyStatus.ACTIVE)
                .auditDetails(AuditDetails.builder().lastModifiedBy("actor").lastModifiedTime(2L).build())
                .members(List.of(member))
                .build();

        repository.update(family);

        verify(jdbcTemplate).update(eq(FamilyQueryBuilder.UPDATE_MEMBER_SQL), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any());
        verify(jdbcTemplate, times(0)).update(eq(FamilyQueryBuilder.INSERT_MEMBER_SQL),
                any(), any(), any(), any(), any(), any(), any(), any(), any(), any(),
                any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any());
    }

    @Test
    @DisplayName("update inserts new member when member id not found")
    void update_InsertsNewMemberWhenMissing() {
        when(jdbcTemplate.queryForObject(eq(FamilyQueryBuilder.EXISTS_MEMBER_SQL), eq(Integer.class), anyString()))
                .thenReturn(0);

        FamilyMember member = FamilyMember.builder()
                .id("mem-new")
                .userUuid("user-9")
                .build();
        Family family = Family.builder()
                .familyId("FAM-2")
                .tenantId("pg.citya")
                .members(List.of(member))
                .build();

        repository.update(family);

        verify(jdbcTemplate).update(eq(FamilyQueryBuilder.INSERT_MEMBER_SQL),
                any(), any(), any(), any(), any(), any(), any(), any(), any(), any(),
                any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any());
    }

    @Test
    @DisplayName("findByFamilyIdAndTenantId returns empty when identifiers blank")
    void findByFamilyIdAndTenantId_BlankArgs() {
        assertTrue(repository.findByFamilyIdAndTenantId("", "pg.citya").isEmpty());
        assertTrue(repository.findByFamilyIdAndTenantId("FAM-1", "  ").isEmpty());
    }

    @Test
    @DisplayName("findByFamilyIdAndTenantId delegates to search and returns first family")
    void findByFamilyIdAndTenantId_ReturnsFirstMatch() {
        Family family = Family.builder().familyId("FAM-10").tenantId("pg.citya").build();
        when(jdbcTemplate.query(anyString(), any(Object[].class), eq(rowMapper)))
                .thenReturn(List.of(family));
        when(jdbcTemplate.query(contains("ug_family_address_details"), any(Object[].class), any(RowMapper.class)))
                .thenReturn(Collections.emptyList());

        Optional<Family> result = repository.findByFamilyIdAndTenantId("FAM-10", "pg.citya");

        assertTrue(result.isPresent());
        assertEquals("FAM-10", result.get().getFamilyId());
    }

    @Test
    @DisplayName("findActiveFamilyIdsByMemberUuid queries JDBC template")
    void findActiveFamilyIdsByMemberUuid_DelegatesToJdbc() {
        when(jdbcTemplate.queryForList(anyString(), any(Object[].class), eq(String.class)))
                .thenReturn(List.of("FAM-A", "FAM-B"));

        List<String> ids = repository.findActiveFamilyIdsByMemberUuid("user-uuid-1");

        assertEquals(2, ids.size());
        verify(jdbcTemplate).queryForList(anyString(), any(Object[].class), eq(String.class));
    }

    @Test
    @DisplayName("saveLineage assigns id and inserts lineage row")
    void saveLineage_PersistsLineage() {
        FamilyLineage lineage = FamilyLineage.builder()
                .parentFamilyId("FAM-P")
                .childFamilyId("FAM-C")
                .actionType(LineageActionType.SPLIT)
                .reason("marriage")
                .build();

        repository.saveLineage(lineage);

        assertNotNull(lineage.getId());
        verify(jdbcTemplate).update(eq(FamilyQueryBuilder.INSERT_LINEAGE_SQL), any(), any(), any(), any(), any(), any());
    }

    @Test
    @DisplayName("findLineageByFamilyId maps lineage rows")
    @SuppressWarnings("unchecked")
    void findLineageByFamilyId_MapsRows() throws Exception {
        when(jdbcTemplate.query(eq(FamilyQueryBuilder.SELECT_LINEAGE_BY_FAMILY_ID_SQL), any(RowMapper.class), any(), any()))
                .thenAnswer(inv -> {
                    RowMapper<FamilyLineage> mapper = inv.getArgument(1);
                    java.sql.ResultSet rs = org.mockito.Mockito.mock(java.sql.ResultSet.class);
                    when(rs.getString("id")).thenReturn("lin-1");
                    when(rs.getString("parent_family_id")).thenReturn("FAM-P");
                    when(rs.getString("child_family_id")).thenReturn("FAM-C");
                    when(rs.getString("action_type")).thenReturn("SPLIT");
                    when(rs.getString("reason")).thenReturn("test");
                    when(rs.getLong("created_time")).thenReturn(99L);
                    return List.of(mapper.mapRow(rs, 0));
                });

        List<FamilyLineage> result = repository.findLineageByFamilyId("FAM-P");

        assertEquals(1, result.size());
        assertEquals(LineageActionType.SPLIT, result.get(0).getActionType());
    }

    @Test
    @DisplayName("search throws CustomException when address batch hydration fails")
    void search_AddressHydrationFailure_ThrowsCustomException() {
        Family base = Family.builder().familyId("FAM-ERR").tenantId("pg.citya").members(Collections.emptyList()).build();
        when(jdbcTemplate.query(anyString(), any(Object[].class), eq(rowMapper)))
                .thenReturn(List.of(base));
        when(jdbcTemplate.query(contains("ug_family_address_details"), any(Object[].class), any(RowMapper.class)))
                .thenThrow(new DataRetrievalFailureException("db down"));

        CustomException ex = assertThrows(CustomException.class,
                () -> repository.search(FamilySearchCriteria.builder().familyId("FAM-ERR").build()));
        assertEquals(FamilyConstants.ERROR_DB_FETCH_FAILED, ex.getCode());
    }

    @Test
    @DisplayName("search throws CustomException when document batch hydration fails")
    void search_DocumentHydrationFailure_ThrowsCustomException() {
        Family base = Family.builder().familyId("FAM-DOC").tenantId("pg.citya").members(Collections.emptyList()).build();
        when(jdbcTemplate.query(anyString(), any(Object[].class), eq(rowMapper)))
                .thenReturn(List.of(base));
        when(jdbcTemplate.query(contains("ug_family_address_details"), any(Object[].class), any(RowMapper.class)))
                .thenReturn(Collections.emptyList());
        when(jdbcTemplate.query(contains("ug_family_document"), any(Object[].class), any(RowMapper.class)))
                .thenThrow(new DataRetrievalFailureException("db down"));

        assertThrows(CustomException.class,
                () -> repository.search(FamilySearchCriteria.builder().familyId("FAM-DOC").build()));
    }

    @Test
    @DisplayName("constructor with null jsonConverter falls back to default converter")
    void constructor_NullJsonConverter_UsesDefault() {
        FamilyRepositoryImpl repo = new FamilyRepositoryImpl(jdbcTemplate, queryBuilder, rowMapper, null);
        Family family = Family.builder()
                .id("f-1")
                .familyId("FAM-NULL-JC")
                .tenantId("pg.citya")
                .build();
        repo.save(family);
        verify(jdbcTemplate, atLeastOnce()).update(eq(FamilyQueryBuilder.INSERT_FAMILY_SQL), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any());
    }

    @Test
    @DisplayName("search returns empty hydration when families list empty from row mapper")
    void search_EmptyFamilies_SkipsHydration() {
        when(jdbcTemplate.query(anyString(), any(Object[].class), eq(rowMapper)))
                .thenReturn(Collections.emptyList());

        List<Family> result = repository.search(FamilySearchCriteria.builder().tenantId("pg.citya").build());

        assertTrue(result.isEmpty());
        verify(jdbcTemplate, times(0)).query(contains("ug_family_address_details"), any(Object[].class), any(RowMapper.class));
    }

    @Test
    @DisplayName("findByFamilyIdAndTenantId returns empty when search yields no rows")
    void findByFamilyIdAndTenantId_NotFound() {
        when(jdbcTemplate.query(anyString(), any(Object[].class), eq(rowMapper)))
                .thenReturn(Collections.emptyList());

        assertFalse(repository.findByFamilyIdAndTenantId("MISSING", "pg.citya").isPresent());
    }

    @Test
    @DisplayName("search hydrates address and member document filestores")
    @SuppressWarnings("unchecked")
    void search_HydratesAddressesAndMemberDocs() throws Exception {
        FamilyMember member = FamilyMember.builder().memberId("MEM-1").userUuid("u1").build();
        Family base = Family.builder().familyId("FAM-H").tenantId("pg.citya").members(List.of(member)).build();
        when(jdbcTemplate.query(anyString(), any(Object[].class), eq(rowMapper))).thenReturn(List.of(base));

        java.sql.ResultSet addr = org.mockito.Mockito.mock(java.sql.ResultSet.class);
        stubAddressRow(addr, "FAM-H");
        java.sql.ResultSet voterDoc = org.mockito.Mockito.mock(java.sql.ResultSet.class);
        stubDocumentRow(voterDoc, "MEM-1", FamilyConstants.DOC_OWNER_VOTER_ID, "fs-voter");

        when(jdbcTemplate.query(contains("ug_family_address_details"), any(Object[].class), any(RowMapper.class)))
                .thenAnswer(inv -> List.of(((RowMapper<FamilyAddressDetail>) inv.getArgument(2)).mapRow(addr, 0)));
        when(jdbcTemplate.query(contains("ug_family_document"), any(Object[].class), any(RowMapper.class)))
                .thenAnswer(inv -> List.of(((RowMapper<FamilyDocument>) inv.getArgument(2)).mapRow(voterDoc, 0)));

        List<Family> out = repository.search(FamilySearchCriteria.builder().familyId("FAM-H").build());
        assertEquals("CityA", out.get(0).getAddressDetails().get(0).getCity());
        assertEquals("fs-voter", out.get(0).getMembers().get(0).getVoterIdDocFilestoreId());
    }

    private void stubAddressRow(java.sql.ResultSet rs, String familyId) throws Exception {
        when(rs.getString("id")).thenReturn("a1");
        when(rs.getString("family_id")).thenReturn(familyId);
        when(rs.getString("address_type")).thenReturn("CURRENT");
        when(rs.getString("house_no")).thenReturn("1");
        when(rs.getString("address_line_1")).thenReturn("L1");
        when(rs.getString("address_line_2")).thenReturn(null);
        when(rs.getString("street_name")).thenReturn("St");
        when(rs.getString("landmark")).thenReturn(null);
        when(rs.getString("city")).thenReturn("CityA");
        when(rs.getString("city_code")).thenReturn("CA");
        when(rs.getString("locality")).thenReturn("Loc");
        when(rs.getString("locality_code")).thenReturn("LC");
        when(rs.getString("pincode")).thenReturn("110001");
        when(rs.getObject("owns_residence_property")).thenReturn(null);
        when(rs.getString("electricity_consumer_no")).thenReturn(null);
        when(rs.getString("electricity_provider")).thenReturn(null);
        when(rs.getString("property_ownership")).thenReturn(null);
        when(rs.getString("electricity_consumer_source")).thenReturn(null);
        when(rs.getString("electricity_bill_filestore_id")).thenReturn(null);
        when(rs.getString("address_proof_filestore_id")).thenReturn(null);
        when(rs.getString("additional_details")).thenReturn(null);
        when(rs.getString("created_by")).thenReturn("c");
        when(rs.getObject("created_time")).thenReturn(1L);
        when(rs.getLong("created_time")).thenReturn(1L);
        when(rs.getString("last_modified_by")).thenReturn("m");
        when(rs.getObject("last_modified_time")).thenReturn(2L);
        when(rs.getLong("last_modified_time")).thenReturn(2L);
    }

    private void stubDocumentRow(java.sql.ResultSet rs, String ownerId, String ownerType, String filestoreId) throws Exception {
        when(rs.getString("id")).thenReturn("d1");
        when(rs.getString("owner_id")).thenReturn(ownerId);
        when(rs.getString("owner_type")).thenReturn(ownerType);
        when(rs.getString("tenant_id")).thenReturn("pg.citya");
        when(rs.getString("document_type")).thenReturn("DOC");
        when(rs.getString("filestore_id")).thenReturn(filestoreId);
        when(rs.getObject("active")).thenReturn(true);
        when(rs.getBoolean("active")).thenReturn(true);
        when(rs.getString("additional_details")).thenReturn(null);
        when(rs.getString("created_by")).thenReturn("c");
        when(rs.getObject("created_time")).thenReturn(1L);
        when(rs.getLong("created_time")).thenReturn(1L);
        when(rs.getString("last_modified_by")).thenReturn("m");
        when(rs.getObject("last_modified_time")).thenReturn(2L);
        when(rs.getLong("last_modified_time")).thenReturn(2L);
    }
}