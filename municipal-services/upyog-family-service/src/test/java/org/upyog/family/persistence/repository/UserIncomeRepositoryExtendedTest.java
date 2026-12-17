package org.upyog.family.persistence.repository;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.upyog.family.config.FamilyConfiguration;
import org.upyog.family.domain.model.asset.UserIncome;
import org.upyog.family.persistence.builder.UserIncomeQueryBuilder;
import org.upyog.family.util.KafkaProducer;
import org.upyog.family.web.contract.asset.IncomeSearchCriteria;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Extended branch coverage tests for {@link UserIncomeRepository}.
 */
@ExtendWith(MockitoExtension.class)
class UserIncomeRepositoryExtendedTest {

    @Mock
    private NamedParameterJdbcTemplate namedParameterJdbcTemplate;

    @Mock
    private KafkaProducer kafkaProducer;

    private UserIncomeRepository repository;

    @BeforeEach
    void setUp() {
        FamilyConfiguration configuration = FamilyConfiguration.builder()
                .saveAssetIncomeTopic("topic-income")
                .assetSearchDefaultLimit(20)
                .assetSearchMaxLimit(100)
                .assetSearchDefaultOffset(0)
                .build();
        repository = new UserIncomeRepository(
                namedParameterJdbcTemplate,
                new ObjectMapper(),
                new UserIncomeQueryBuilder(configuration),
                kafkaProducer,
                configuration);
    }

    @Test
    @DisplayName("saveIncome blocks foreign id overwrite and assigns defaults")
    void saveIncome_ForeignIdAndDefaults() {
        when(namedParameterJdbcTemplate.query(
                eq(UserIncomeQueryBuilder.SELECT_INCOME_USER_UUID_BY_ID_SQL), anyMap(), any(RowMapper.class)))
                .thenReturn(List.of("other-user"));

        UserIncome income = UserIncome.builder().id("inc-foreign").userUuid("user-1").build();
        repository.saveIncome(income);

        assertFalse("inc-foreign".equals(income.getId()));
        assertEquals("ACTIVE", income.getStatus());
        assertNotNull(income.getCreatedTime());
        verify(kafkaProducer).push(eq("topic-income"), anyMap());
    }

    @Test
    @DisplayName("findIncomeById maps row with documents and invalid JSON")
    @SuppressWarnings("unchecked")
    void findIncomeById_MapsRow() throws Exception {
        ResultSet rs = mockIncomeRow();
        when(namedParameterJdbcTemplate.query(
                eq(UserIncomeQueryBuilder.SELECT_INCOME_BY_ID_SQL), anyMap(), any(RowMapper.class)))
                .thenAnswer(inv -> List.of(((RowMapper<UserIncome>) inv.getArgument(2)).mapRow(rs, 0)));

        UserIncome income = repository.findIncomeById("inc-1");
        assertEquals("inc-1", income.getId());
        assertNotNull(income.getSalaryProofDocument());
        assertNotNull(income.getTaxProofDocument());
    }

    @Test
    @DisplayName("searchIncome returns empty list on database error")
    void searchIncome_ErrorReturnsEmpty() {
        when(namedParameterJdbcTemplate.query(anyString(), anyMap(), any(RowMapper.class)))
                .thenThrow(new RuntimeException("db"));
        assertTrue(repository.searchIncome(IncomeSearchCriteria.builder().userUuid("u").build()).isEmpty());
    }

    @Test
    @DisplayName("updateIncomeStatus updates record when ownership matches")
    @SuppressWarnings("unchecked")
    void updateIncomeStatus_Success() throws Exception {
        ResultSet rs = mockIncomeRow();
        when(namedParameterJdbcTemplate.query(anyString(), anyMap(), any(RowMapper.class)))
                .thenAnswer(inv -> List.of(((RowMapper<UserIncome>) inv.getArgument(2)).mapRow(rs, 0)));

        assertTrue(repository.updateIncomeStatus("inc-1", "user-1", "INACTIVE", "actor"));
    }

    @Test
    @DisplayName("batch income lookups group results")
    @SuppressWarnings("unchecked")
    void findActiveIncomeListsByUserUuids_Groups() throws Exception {
        ResultSet rs = mockIncomeRow();
        when(namedParameterJdbcTemplate.query(anyString(), anyMap(), any(RowMapper.class)))
                .thenAnswer(inv -> List.of(((RowMapper<UserIncome>) inv.getArgument(2)).mapRow(rs, 0)));

        Map<String, List<UserIncome>> grouped = repository.findActiveIncomeListsByUserUuids(List.of("user-1"), true);
        assertEquals(1, grouped.get("user-1").size());
        assertEquals(1, repository.findActiveIncomesByUserUuids(List.of("user-1"), true).size());
    }

    @Test
    @DisplayName("saveIncome assigns UUID and default flags when id blank")
    void saveIncome_BlankId() {
        UserIncome income = UserIncome.builder().userUuid("user-1").build();
        repository.saveIncome(income);
        assertNotNull(income.getId());
        assertFalse(income.getIsVerified());
    }

    @Test
    @DisplayName("findIncomeById returns null on database failure")
    void findIncomeById_Error() {
        when(namedParameterJdbcTemplate.query(anyString(), anyMap(), any(RowMapper.class)))
                .thenThrow(new RuntimeException("db"));
        assertNull(repository.findIncomeById("inc-x"));
    }

    @Test
    @DisplayName("lookup helpers handle blank ids and failures")
    void lookupHelpers() {
        assertNull(repository.findActiveIncomeIdByUserUuid(" "));
        when(namedParameterJdbcTemplate.query(anyString(), anyMap(), any(RowMapper.class)))
                .thenThrow(new RuntimeException("x"));
        assertNull(repository.findActiveIncomeIdByUserUuid("user-1"));
        assertNull(repository.findActiveIncomeByUserUuid("user-1", true));
        assertTrue(repository.findActiveIncomeListsByUserUuids(null, true).isEmpty());
    }

    private ResultSet mockIncomeRow() throws Exception {
        ResultSet rs = mock(ResultSet.class);
        when(rs.getString("i_salary_proof_doc_id")).thenReturn("sal-doc");
        when(rs.getString("i_tax_proof_doc_id")).thenReturn("tax-doc");
        when(rs.getString("i_additional_details")).thenReturn("not-json");
        when(rs.getObject("i_has_pan_card")).thenReturn(true);
        when(rs.getBoolean("i_has_pan_card")).thenReturn(true);
        when(rs.getString("i_id")).thenReturn("inc-1");
        when(rs.getString("i_user_uuid")).thenReturn("user-1");
        when(rs.getString("i_tenant_id")).thenReturn("pg.citya");
        when(rs.getString("i_source_of_income")).thenReturn("SALARY");
        when(rs.getBigDecimal("i_annual_income")).thenReturn(new BigDecimal("500000"));
        when(rs.getString("i_identifier_type")).thenReturn("PAN");
        when(rs.getString("i_identifier_value")).thenReturn("ABCDE1234F");
        when(rs.getObject("i_is_verified")).thenReturn(false);
        when(rs.getBoolean("i_is_verified")).thenReturn(false);
        when(rs.getString("i_verification_source")).thenReturn(null);
        when(rs.getObject("i_verification_date")).thenReturn(null);
        when(rs.getObject("i_otp_verified")).thenReturn(false);
        when(rs.getBoolean("i_otp_verified")).thenReturn(false);
        when(rs.getString("i_status")).thenReturn("ACTIVE");
        when(rs.getString("i_created_by")).thenReturn("c");
        when(rs.getLong("i_created_time")).thenReturn(1L);
        when(rs.getString("i_last_modified_by")).thenReturn("m");
        when(rs.getObject("i_last_modified_time")).thenReturn(2L);
        when(rs.getLong("i_last_modified_time")).thenReturn(2L);
        return rs;
    }
}