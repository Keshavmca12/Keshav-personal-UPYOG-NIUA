package org.upyog.family.persistence.rowmapper;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.upyog.family.domain.model.ExitReason;
import org.upyog.family.domain.model.FamilyStatus;
import org.upyog.family.domain.model.MemberStatus;
import org.upyog.family.web.contract.Family;
import org.upyog.family.web.contract.FamilyMember;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link FamilyRowMapper} ResultSet aggregation.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class FamilyRowMapperTest {

    private FamilyRowMapper rowMapper;

    @BeforeEach
    void setUp() {
        rowMapper = new FamilyRowMapper(new ObjectMapper());
    }

    @Test
    @DisplayName("extractData skips rows with blank family_id")
    void extractData_SkipsBlankFamilyId() throws Exception {
        ResultSet rs = mock(ResultSet.class);
        when(rs.next()).thenReturn(true, false);
        when(rs.getString("f_family_id")).thenReturn("  ");

        List<Family> families = rowMapper.extractData(rs);

        assertTrue(families.isEmpty());
    }

    @Test
    @DisplayName("extractData aggregates family and member from joined row")
    void extractData_MapsFamilyAndMember() throws Exception {
        ResultSet rs = mockFamilyMemberRow(false);

        List<Family> families = rowMapper.extractData(rs);

        assertEquals(1, families.size());
        Family family = families.get(0);
        assertEquals("FAM-100", family.getFamilyId());
        assertEquals(FamilyStatus.ACTIVE, family.getStatus());
        assertEquals("APP-001", family.getApplicationNo());
        assertEquals("CERT-9", family.getFamilyCertificateId());
        assertNotNull(family.getAdditionalDetails());
        assertEquals(1, family.getMembers().size());

        FamilyMember member = family.getMembers().get(0);
        assertEquals("m-uuid-1", member.getId());
        assertEquals("MEM-100", member.getMemberId());
        assertEquals(MemberStatus.ACTIVE, member.getStatus());
        assertEquals(ExitReason.OTHER, member.getExitReason());
        assertEquals(Boolean.TRUE, member.getResidingInIndia());
        assertEquals(new BigDecimal("40.00"), member.getDivyangPercentage());
    }

    @Test
    @DisplayName("extractData deduplicates members with same m_id on subsequent rows")
    void extractData_DeduplicatesMembers() throws Exception {
        ResultSet rs = mock(ResultSet.class);
        when(rs.next()).thenReturn(true, true, false);

        stubSharedFamilyColumns(rs);
        when(rs.getString("m_id")).thenReturn("m-uuid-1", "m-uuid-1");
        stubMemberColumns(rs);

        List<Family> families = rowMapper.extractData(rs);

        assertEquals(1, families.get(0).getMembers().size());
    }

    @Test
    @DisplayName("extractData tolerates invalid family additional_details JSON")
    void extractData_InvalidFamilyJson_StillMaps() throws Exception {
        ResultSet rs = mock(ResultSet.class);
        when(rs.next()).thenReturn(true, false);
        stubSharedFamilyColumns(rs);
        when(rs.getString("f_additional_details")).thenReturn("{not-json");
        when(rs.getString("m_id")).thenReturn(null);

        List<Family> families = rowMapper.extractData(rs);

        assertEquals(1, families.size());
        assertNull(families.get(0).getAdditionalDetails());
    }

    @Test
    @DisplayName("extractData tolerates missing optional member columns via safe getters")
    void extractData_MissingOptionalColumns() throws Exception {
        ResultSet rs = mock(ResultSet.class);
        when(rs.next()).thenReturn(true, false);
        when(rs.getString("f_family_id")).thenReturn("FAM-OPT");
        when(rs.getString("f_id")).thenReturn("id-1");
        when(rs.getString("f_tenant_id")).thenReturn("pg.citya");
        when(rs.getString("f_head_user_uuid")).thenReturn("head-1");
        when(rs.getString("f_category")).thenReturn("GENERAL");
        when(rs.getString("f_status")).thenReturn("ACTIVE");
        when(rs.getString("f_family_type")).thenReturn("UPYOG_INTERNAL");
        when(rs.getString("f_created_by")).thenReturn("sys");
        when(rs.getLong("f_created_time")).thenReturn(1L);
        when(rs.getString("f_last_modified_by")).thenReturn("sys");
        when(rs.getLong("f_last_modified_time")).thenReturn(2L);
        when(rs.getString("f_additional_details")).thenReturn(null);
        when(rs.getString("f_family_address_property_id")).thenThrow(new SQLException("col missing"));
        when(rs.getString("m_id")).thenReturn("m-1");
        when(rs.getString("m_member_id")).thenThrow(new SQLException("col missing"));
        when(rs.getString("m_family_id")).thenReturn("FAM-OPT");
        when(rs.getString("m_tenant_id")).thenReturn("pg.citya");
        when(rs.getString("m_user_uuid")).thenReturn("u-1");
        when(rs.getString("m_relationship")).thenReturn("SELF");
        when(rs.getBoolean("m_is_head")).thenReturn(true);
        when(rs.getBoolean("m_is_verified")).thenReturn(false);
        when(rs.getBoolean("m_active")).thenReturn(true);
        when(rs.getString("m_status")).thenReturn("ACTIVE");
        when(rs.getString("m_exit_reason")).thenReturn(null);
        when(rs.getObject("m_exit_date")).thenReturn(null);
        when(rs.getString("m_consent_token")).thenReturn(null);
        when(rs.getObject("m_consent_date")).thenReturn(null);
        when(rs.getLong("m_effective_from")).thenReturn(0L);
        when(rs.getLong("m_effective_to")).thenReturn(0L);
        when(rs.getString("m_additional_details")).thenReturn(null);
        when(rs.getString("m_created_by")).thenReturn("sys");
        when(rs.getLong("m_created_time")).thenReturn(1L);
        when(rs.getString("m_last_modified_by")).thenReturn("sys");
        when(rs.getLong("m_last_modified_time")).thenReturn(2L);
        when(rs.getString("m_residing_in_india")).thenThrow(new SQLException("col missing"));
        when(rs.getString("m_marital_status")).thenThrow(new SQLException("col missing"));
        when(rs.getString("m_is_voter_in_state")).thenThrow(new SQLException("col missing"));
        when(rs.getString("m_voter_id_number")).thenThrow(new SQLException("col missing"));
        when(rs.getString("m_voter_id_issue_date")).thenThrow(new SQLException("col missing"));
        when(rs.getString("m_voter_electoral_registration_officer")).thenThrow(new SQLException("col missing"));
        when(rs.getString("m_is_divyang")).thenThrow(new SQLException("col missing"));
        when(rs.getString("m_divyang_type")).thenThrow(new SQLException("col missing"));
        when(rs.getBigDecimal("m_divyang_percentage")).thenThrow(new SQLException("col missing"));
        when(rs.getString("m_divyang_certificate_issued_by")).thenThrow(new SQLException("col missing"));
        when(rs.getString("m_divyang_certificate_validity")).thenThrow(new SQLException("col missing"));

        List<Family> families = rowMapper.extractData(rs);

        assertEquals(1, families.get(0).getMembers().size());
        assertNull(families.get(0).getMembers().get(0).getMemberId());
    }

    private ResultSet mockFamilyMemberRow(boolean approvalDateNull) throws SQLException {
        ResultSet rs = mock(ResultSet.class);
        when(rs.next()).thenReturn(true, false);
        stubSharedFamilyColumns(rs);
        if (approvalDateNull) {
            when(rs.getLong("f_approval_date")).thenReturn(0L);
            when(rs.wasNull()).thenReturn(true);
        } else {
            when(rs.getLong("f_approval_date")).thenReturn(1700000000000L);
            when(rs.wasNull()).thenReturn(false);
        }
        when(rs.getString("m_id")).thenReturn("m-uuid-1");
        stubMemberColumns(rs);
        return rs;
    }

    private void stubSharedFamilyColumns(ResultSet rs) throws SQLException {
        when(rs.getString("f_family_id")).thenReturn("FAM-100");
        when(rs.getString("f_id")).thenReturn("f-db-1");
        when(rs.getString("f_tenant_id")).thenReturn("pg.citya");
        when(rs.getString("f_head_user_uuid")).thenReturn("head-uuid");
        when(rs.getString("f_category")).thenReturn("GENERAL");
        when(rs.getString("f_status")).thenReturn("ACTIVE");
        when(rs.getString("f_family_type")).thenReturn("UPYOG_INTERNAL");
        when(rs.getString("f_created_by")).thenReturn("creator");
        when(rs.getLong("f_created_time")).thenReturn(100L);
        when(rs.getString("f_last_modified_by")).thenReturn("modifier");
        when(rs.getLong("f_last_modified_time")).thenReturn(200L);
        when(rs.getString("f_additional_details")).thenReturn("{\"source\":\"test\"}");
        when(rs.getString("f_family_address_property_id")).thenReturn("prop-1");
        when(rs.getString("f_family_source")).thenReturn("PORTAL");
        when(rs.getString("f_occupation")).thenReturn("FARMER");
        when(rs.getString("f_application_status")).thenReturn("APPROVED");
        when(rs.getString("f_application_no")).thenReturn("APP-001");
        when(rs.getString("f_approved_by")).thenReturn("officer-1");
        when(rs.getLong("f_approval_date")).thenReturn(1700000000000L);
        when(rs.wasNull()).thenReturn(false);
        when(rs.getString("f_family_certificate_id")).thenReturn("CERT-9");
    }

    private void stubMemberColumns(ResultSet rs) throws SQLException {
        when(rs.getString("m_member_id")).thenReturn("MEM-100");
        when(rs.getString("m_family_id")).thenReturn("FAM-100");
        when(rs.getString("m_tenant_id")).thenReturn("pg.citya");
        when(rs.getString("m_user_uuid")).thenReturn("member-uuid");
        when(rs.getString("m_relationship")).thenReturn("SON");
        when(rs.getBoolean("m_is_head")).thenReturn(false);
        when(rs.getBoolean("m_is_verified")).thenReturn(true);
        when(rs.getBoolean("m_active")).thenReturn(true);
        when(rs.getString("m_status")).thenReturn("ACTIVE");
        when(rs.getString("m_exit_reason")).thenReturn("OTHER");
        when(rs.getObject("m_exit_date")).thenReturn(50L);
        when(rs.getLong("m_exit_date")).thenReturn(50L);
        when(rs.getString("m_consent_token")).thenReturn("token-1");
        when(rs.getObject("m_consent_date")).thenReturn(60L);
        when(rs.getLong("m_consent_date")).thenReturn(60L);
        when(rs.getLong("m_effective_from")).thenReturn(1L);
        when(rs.getLong("m_effective_to")).thenReturn(2L);
        when(rs.getString("m_additional_details")).thenReturn("{\"note\":\"member\"}");
        when(rs.getString("m_created_by")).thenReturn("creator");
        when(rs.getLong("m_created_time")).thenReturn(10L);
        when(rs.getString("m_last_modified_by")).thenReturn("modifier");
        when(rs.getLong("m_last_modified_time")).thenReturn(20L);
        when(rs.getString("m_residing_in_india")).thenReturn("true");
        when(rs.getObject("m_residing_in_india")).thenReturn(true);
        when(rs.getBoolean("m_residing_in_india")).thenReturn(true);
        when(rs.getString("m_marital_status")).thenReturn("MARRIED");
        when(rs.getString("m_is_voter_in_state")).thenReturn("true");
        when(rs.getObject("m_is_voter_in_state")).thenReturn(true);
        when(rs.getBoolean("m_is_voter_in_state")).thenReturn(true);
        when(rs.getString("m_voter_id_number")).thenReturn("VOTER-1");
        when(rs.getString("m_voter_id_issue_date")).thenReturn("2020-01-01");
        when(rs.getString("m_voter_electoral_registration_officer")).thenReturn("ERO");
        when(rs.getString("m_is_divyang")).thenReturn("true");
        when(rs.getObject("m_is_divyang")).thenReturn(true);
        when(rs.getBoolean("m_is_divyang")).thenReturn(true);
        when(rs.getString("m_divyang_type")).thenReturn("LOCOMOTOR");
        when(rs.getBigDecimal("m_divyang_percentage")).thenReturn(new BigDecimal("40.00"));
        when(rs.getString("m_divyang_certificate_issued_by")).thenReturn("AUTH");
        when(rs.getString("m_divyang_certificate_validity")).thenReturn("2027-12-31");
    }
}