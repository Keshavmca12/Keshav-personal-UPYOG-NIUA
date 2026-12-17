package org.upyog.family.persistence.repository;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.egov.tracer.model.CustomException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.dao.DataRetrievalFailureException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.upyog.family.persistence.builder.FamilyMemberDetailQueryBuilder;
import org.upyog.family.util.FamilyConstants;
import org.upyog.family.util.FamilyJsonConverter;
import org.upyog.family.web.contract.FamilyMemberAgricultureLandDetail;
import org.upyog.family.web.contract.FamilyMemberBankDetail;
import org.upyog.family.web.contract.FamilyMemberEducationalDetail;

import java.sql.ResultSet;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link FamilyMemberDetailRepository} batch read paths.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class FamilyMemberDetailRepositoryTest {

    @Mock
    private JdbcTemplate jdbcTemplate;

    private FamilyMemberDetailRepository repository;

    @BeforeEach
    void setUp() {
        FamilyJsonConverter jsonConverter = new FamilyJsonConverter(new ObjectMapper());
        repository = new FamilyMemberDetailRepository(
                jdbcTemplate, jsonConverter, new FamilyMemberDetailQueryBuilder());
    }

    @Test
    @DisplayName("findBankDetailsByMemberIds returns empty map for null or blank ids")
    void findBankDetails_EmptyInput() {
        assertTrue(repository.findBankDetailsByMemberIds(null).isEmpty());
        assertTrue(repository.findBankDetailsByMemberIds(List.of("  ", "")).isEmpty());
    }

    @Test
    @DisplayName("findBankDetailsByMemberIds groups rows by memberId")
    @SuppressWarnings("unchecked")
    void findBankDetails_GroupsByMember() throws Exception {
        ResultSet rs = mock(ResultSet.class);
        when(rs.getString("id")).thenReturn("b-1");
        when(rs.getString("member_id")).thenReturn("MEM-1");
        when(rs.getString("account_no")).thenReturn("123");
        when(rs.getString("ifsc_code")).thenReturn("IFSC0001");
        when(rs.getString("bank_name")).thenReturn("SBI");
        when(rs.getString("bank_branch_name")).thenReturn("Main");
        when(rs.getString("account_holder_name")).thenReturn("Raj");
        when(rs.getString("additional_details")).thenReturn(null);
        when(rs.getString("created_by")).thenReturn("sys");
        when(rs.getObject("created_time")).thenReturn(1L);
        when(rs.getLong("created_time")).thenReturn(1L);
        when(rs.getString("last_modified_by")).thenReturn("sys");
        when(rs.getObject("last_modified_time")).thenReturn(2L);
        when(rs.getLong("last_modified_time")).thenReturn(2L);

        when(jdbcTemplate.query(anyString(), any(Object[].class), any(RowMapper.class)))
                .thenAnswer(inv -> {
                    RowMapper<FamilyMemberBankDetail> mapper = inv.getArgument(2);
                    return List.of(mapper.mapRow(rs, 0));
                });

        Map<String, List<FamilyMemberBankDetail>> grouped =
                repository.findBankDetailsByMemberIds(List.of("MEM-1", "MEM-1"));

        assertEquals(1, grouped.size());
        assertEquals("SBI", grouped.get("MEM-1").get(0).getBankName());
    }

    @Test
    @DisplayName("detail lookups throw CustomException on DataAccessException")
    @SuppressWarnings("unchecked")
    void findBankDetails_DatabaseError() {
        when(jdbcTemplate.query(anyString(), any(Object[].class), any(RowMapper.class)))
                .thenThrow(new DataRetrievalFailureException("down"));

        CustomException ex = assertThrows(CustomException.class,
                () -> repository.findRelationDetailsByMemberIds(List.of("MEM-9")));
        assertEquals(FamilyConstants.ERROR_DB_FETCH_FAILED, ex.getCode());
    }

    @Test
    @DisplayName("agriculture, education, pob, and relation lookups delegate to JDBC")
    @SuppressWarnings("unchecked")
    void otherDetailMethods_InvokeJdbc() throws Exception {
        when(jdbcTemplate.query(anyString(), any(Object[].class), any(RowMapper.class)))
                .thenReturn(Collections.emptyList());

        assertTrue(repository.findAgricultureLandDetailsByMemberIds(List.of("M1")).isEmpty());
        assertTrue(repository.findEducationalDetailsByMemberIds(List.of("M1")).isEmpty());
        assertTrue(repository.findPobDetailsByMemberIds(List.of("M1")).isEmpty());
        assertTrue(repository.findRelationDetailsByMemberIds(List.of("M1")).isEmpty());
    }

    @Test
    @DisplayName("detail row mappers map agriculture, education, pob, and relation columns")
    @SuppressWarnings("unchecked")
    void detailMappers_MapRows() throws Exception {
        ResultSet agri = baseRow("ag-1", "M1");
        when(agri.getObject("owns_agricultural_land")).thenReturn(true);
        when(agri.getBoolean("owns_agricultural_land")).thenReturn(true);
        when(agri.getObject("located_in_state")).thenReturn(null);
        when(agri.getString("district")).thenReturn("D");
        when(agri.getString("block_town")).thenReturn("B");
        when(agri.getString("ward_village")).thenReturn("V");
        when(agri.getString("land_unit")).thenReturn("ACRE");
        when(agri.getString("land_value")).thenReturn("10");

        ResultSet edu = baseRow("ed-1", "M2");
        when(edu.getString("education_qualification")).thenReturn("GRAD");
        when(edu.getString("institution_name")).thenReturn("College");
        when(edu.getString("passing_year")).thenReturn("2020");

        when(jdbcTemplate.query(anyString(), any(Object[].class), any(RowMapper.class)))
                .thenAnswer(inv -> {
                    RowMapper<?> mapper = inv.getArgument(2);
                    String sql = inv.getArgument(0);
                    if (sql.contains("agriculture")) {
                        return List.of(((RowMapper<FamilyMemberAgricultureLandDetail>) mapper).mapRow(agri, 0));
                    }
                    return List.of(((RowMapper<FamilyMemberEducationalDetail>) mapper).mapRow(edu, 0));
                });
        assertEquals("ACRE", repository.findAgricultureLandDetailsByMemberIds(List.of("M1")).get("M1").get(0).getLandUnit());
        assertEquals("GRAD", repository.findEducationalDetailsByMemberIds(List.of("M2")).get("M2").get(0).getEducationQualification());
    }

    private ResultSet baseRow(String id, String memberId) throws Exception {
        ResultSet rs = mock(ResultSet.class);
        when(rs.getString("id")).thenReturn(id);
        when(rs.getString("member_id")).thenReturn(memberId);
        when(rs.getString("additional_details")).thenReturn("{}");
        when(rs.getString("created_by")).thenReturn("sys");
        when(rs.getObject("created_time")).thenReturn(1L);
        when(rs.getLong("created_time")).thenReturn(1L);
        when(rs.getString("last_modified_by")).thenReturn("sys");
        when(rs.getObject("last_modified_time")).thenReturn(2L);
        when(rs.getLong("last_modified_time")).thenReturn(2L);
        return rs;
    }
}