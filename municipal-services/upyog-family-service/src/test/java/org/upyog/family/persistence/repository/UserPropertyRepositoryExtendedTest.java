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
import org.upyog.family.domain.model.asset.PropertyOwner;
import org.upyog.family.domain.model.asset.RuralPropertyDetail;
import org.upyog.family.domain.model.asset.UrbanPropertyDetail;
import org.upyog.family.domain.model.asset.UserProperty;
import org.upyog.family.persistence.builder.UserPropertyQueryBuilder;
import org.upyog.family.util.AssetConstants;
import org.upyog.family.util.KafkaProducer;
import org.upyog.family.web.contract.asset.RuralPropertySearchCriteria;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.util.Collections;
import java.util.HashMap;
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
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Extended branch coverage tests for {@link UserPropertyRepository}.
 */
@ExtendWith(MockitoExtension.class)
class UserPropertyRepositoryExtendedTest {

    @Mock
    private NamedParameterJdbcTemplate namedParameterJdbcTemplate;

    @Mock
    private KafkaProducer kafkaProducer;

  private UserPropertyQueryBuilder queryBuilder;
    private ObjectMapper objectMapper;
    private UserPropertyRepository repository;

    @BeforeEach
    void setUp() {
        FamilyConfiguration configuration = FamilyConfiguration.builder()
                .saveAssetPropertyTopic("topic-prop")
                .assetSearchDefaultLimit(20)
                .assetSearchMaxLimit(100)
                .assetSearchDefaultOffset(0)
                .build();
        queryBuilder = new UserPropertyQueryBuilder(configuration);
        objectMapper = new ObjectMapper();
        repository = new UserPropertyRepository(
                namedParameterJdbcTemplate, objectMapper, queryBuilder, kafkaProducer, configuration);
    }

    @Test
    @DisplayName("saveProperty reuses rural id and assigns UUID when none exists")
    void saveProperty_RuralDedupAndNewUuid() {
        when(namedParameterJdbcTemplate.query(
                eq(UserPropertyQueryBuilder.SELECT_RURAL_PROPERTY_RECORD_ID_SQL), anyMap(), any(RowMapper.class)))
                .thenReturn(List.of("rural-id"));

        UserProperty rural = UserProperty.builder().userUuid("user-1")
                .ruralPropertyDetail(RuralPropertyDetail.builder().surveyNumber("S-1").build()).build();
        repository.saveProperty(rural);
        assertEquals("rural-id", rural.getId());

        UserProperty fresh = UserProperty.builder().userUuid("user-2").build();
        repository.saveProperty(fresh);
        assertNotNull(fresh.getId());
    }

    @Test
    @DisplayName("saveProperty reuses urban property id when natural key exists")
    void saveProperty_UrbanDedup() {
        when(namedParameterJdbcTemplate.query(
                eq(UserPropertyQueryBuilder.SELECT_URBAN_PROPERTY_RECORD_ID_SQL), anyMap(), any(RowMapper.class)))
                .thenReturn(List.of("existing-urban-id"));

        UserProperty property = UserProperty.builder()
                .userUuid("user-1")
                .urbanPropertyDetail(UrbanPropertyDetail.builder().upyogPropertyId("PB-PT-001").build())
                .build();

        repository.saveProperty(property);

        assertEquals("existing-urban-id", property.getId());
        verify(kafkaProducer).push(eq("topic-prop"), anyMap());
    }

    @Test
    @DisplayName("saveProperty regenerates id when supplied id owned by another user")
    void saveProperty_ForeignIdRegenerated() {
        when(namedParameterJdbcTemplate.query(
                eq(UserPropertyQueryBuilder.SELECT_PROPERTY_USER_UUID_BY_ID_SQL), anyMap(), any(RowMapper.class)))
                .thenReturn(List.of("other-user"));

        UserProperty property = UserProperty.builder()
                .id("foreign-id")
                .userUuid("user-1")
                .build();

        repository.saveProperty(property);

        assertNotNull(property.getId());
        assertFalse("foreign-id".equals(property.getId()));
    }

    @Test
    @DisplayName("saveProperty normalizes rural children and reuses existing owner id")
    void saveProperty_NormalizesOwners() {
        when(namedParameterJdbcTemplate.query(
                eq(UserPropertyQueryBuilder.SELECT_PROPERTY_OWNER_ID_BY_PROPERTY_AND_USER_SQL), anyMap(), any(RowMapper.class)))
                .thenReturn(List.of("owner-row-1"));

        PropertyOwner owner = PropertyOwner.builder().userUuid("co-owner").build();
        UserProperty property = UserProperty.builder()
                .id("prop-1")
                .userUuid("user-1")
                .tenantId("pg.citya")
                .createdBy("actor")
                .ruralPropertyDetail(RuralPropertyDetail.builder().surveyNumber("K-1").build())
                .owners(List.of(owner))
                .build();

        repository.saveProperty(property);

        assertEquals("owner-row-1", owner.getId());
        assertEquals("prop-1", owner.getPropertyId());
        assertNotNull(owner.getAuditId());
        assertEquals("prop-1", property.getRuralPropertyDetail().getPropertyRecordId());
    }

    @Test
    @DisplayName("saveProperty without kafka producer does not fail")
    void saveProperty_NoKafka() {
        UserPropertyRepository noKafkaRepo = new UserPropertyRepository(
                namedParameterJdbcTemplate, objectMapper, queryBuilder);

        UserProperty property = UserProperty.builder()
                .id("p-2")
                .userUuid("user-2")
                .build();

        noKafkaRepo.saveProperty(property);
        verify(kafkaProducer, never()).push(anyString(), anyMap());
    }

    @Test
    @DisplayName("lookup helpers return null for blank input or DB errors")
    void lookupHelpers_BlankAndErrors() {
        assertNull(repository.findUrbanPropertyId(null, "x"));
        assertNull(repository.findRuralPropertyId("u", ""));
        assertNull(repository.findUserUuidByPropertyId("  "));

        when(namedParameterJdbcTemplate.query(anyString(), anyMap(), any(RowMapper.class)))
                .thenThrow(new RuntimeException("db"));

        assertNull(repository.findUrbanPropertyId("user-1", "PB-1"));
        assertNull(repository.findUserUuidByPropertyId("id-1"));
    }

    @Test
    @DisplayName("findActiveLinkedUsersForUrbanProperty returns mapped rows")
    @SuppressWarnings("unchecked")
    void findActiveLinkedUsers_Success() throws Exception {
        ResultSet rs = mock(ResultSet.class);
        when(rs.getString(AssetConstants.COL_USER_UUID)).thenReturn("u-1");
        when(rs.getString(AssetConstants.COL_PROPERTY_RECORD_ID)).thenReturn("rec-1");
        when(rs.getString(AssetConstants.COL_OWNERSHIP_TYPE)).thenReturn("INDIVIDUAL");

        when(namedParameterJdbcTemplate.query(
                eq(UserPropertyQueryBuilder.SELECT_LINKED_USERS_BY_UPYOG_PROPERTY_ID_SQL), anyMap(), any(RowMapper.class)))
                .thenAnswer(inv -> {
                    RowMapper<Map<String, Object>> mapper = inv.getArgument(2);
                    return List.of(mapper.mapRow(rs, 0));
                });

        List<Map<String, Object>> rows = repository.findActiveLinkedUsersForUrbanProperty("pg.citya", "PB-PT-1");

        assertEquals(1, rows.size());
        assertEquals("u-1", rows.get(0).get(AssetConstants.JSON_KEY_USER_UUID));
    }

    @Test
    @DisplayName("searchRuralProperties hydrates owners for returned properties")
    @SuppressWarnings("unchecked")
    void searchRuralProperties_HydratesOwners() throws Exception {
        ResultSet propRs = mock(ResultSet.class);
        when(propRs.getString("r_property_record_id")).thenReturn("rec-r1");
        when(propRs.getString("r_property_id")).thenReturn("RID-1");
        when(propRs.getString("r_tenant_id")).thenReturn("pg.citya");
        when(propRs.getString("r_gram_panchayat")).thenReturn("GP");
        when(propRs.getString("r_village_name")).thenReturn("Village");
        when(propRs.getString("r_ward_number")).thenReturn("W1");
        when(propRs.getString("r_property_address")).thenReturn("Addr");
        when(propRs.getString("r_property_type")).thenReturn("HOUSE");
        when(propRs.getString("r_property_usage")).thenReturn("RES");
        when(propRs.getString("r_survey_number")).thenReturn("S-1");
        when(propRs.getString("r_created_by")).thenReturn("c");
        when(propRs.getLong("r_created_time")).thenReturn(1L);
        when(propRs.getString("r_last_modified_by")).thenReturn("m");
        when(propRs.getLong("r_last_modified_time")).thenReturn(2L);
        when(propRs.getString("p_document_id")).thenReturn("doc-1");
        when(propRs.getString("p_additional_details")).thenReturn("{\"k\":\"v\"}");
        when(propRs.getString("p_id")).thenReturn("prop-r1");
        when(propRs.getString("p_user_uuid")).thenReturn("user-r1");
        when(propRs.getString("p_tenant_id")).thenReturn("pg.citya");
        when(propRs.getString("p_locality_type")).thenReturn("RURAL");
        when(propRs.getString("p_ownership_type")).thenReturn("INDIVIDUAL");
        when(propRs.getBoolean("p_declaration_confirmed")).thenReturn(true);
        when(propRs.getString("p_status")).thenReturn("ACTIVE");
        when(propRs.getString("p_created_by")).thenReturn("c");
        when(propRs.getLong("p_created_time")).thenReturn(1L);
        when(propRs.getString("p_last_modified_by")).thenReturn("m");
        when(propRs.getLong("p_last_modified_time")).thenReturn(2L);

        ResultSet ownerRs = mock(ResultSet.class);
        when(ownerRs.getString("id")).thenReturn("own-1");
        when(ownerRs.getString("property_id")).thenReturn("prop-r1");
        when(ownerRs.getString("tenant_id")).thenReturn("pg.citya");
        when(ownerRs.getString("owner_type")).thenReturn("INDIVIDUAL");
        when(ownerRs.getString("user_uuid")).thenReturn("user-r1");
        when(ownerRs.getBoolean("active")).thenReturn(true);
        when(ownerRs.getString("additional_details")).thenReturn("bad-json");
        when(ownerRs.getString("created_by")).thenReturn("c");
        when(ownerRs.getLong("created_time")).thenReturn(1L);
        when(ownerRs.getString("last_modified_by")).thenReturn("m");
        when(ownerRs.getLong("last_modified_time")).thenReturn(2L);

        when(namedParameterJdbcTemplate.query(anyString(), anyMap(), any(RowMapper.class)))
                .thenAnswer(inv -> {
                    String sql = inv.getArgument(0);
                    RowMapper<?> mapper = inv.getArgument(2);
                    if (sql.contains("ug_user_property_owner")) {
                        return List.of(((RowMapper<PropertyOwner>) mapper).mapRow(ownerRs, 0));
                    }
                    return List.of(((RowMapper<UserProperty>) mapper).mapRow(propRs, 0));
                });

        List<UserProperty> properties = repository.searchRuralProperties(
                RuralPropertySearchCriteria.builder().userUuid("user-r1").build());

        assertEquals(1, properties.size());
        assertEquals(1, properties.get(0).getOwners().size());
        assertEquals("doc-1", properties.get(0).getDocument().getId());
    }

    @Test
    @DisplayName("findPropertiesByUserUuid maps urban and rural columns")
    @SuppressWarnings("unchecked")
    void findPropertiesByUserUuid_MapsUrbanRural() throws Exception {
        ResultSet rs = mockUserPropertyRow();

        when(namedParameterJdbcTemplate.query(anyString(), anyMap(), any(RowMapper.class)))
                .thenAnswer(inv -> {
                    RowMapper<UserProperty> mapper = inv.getArgument(2);
                    return List.of(mapper.mapRow(rs, 0));
                });

        List<UserProperty> list = repository.findPropertiesByUserUuid("user-1", null);
        assertEquals(1, list.size());
        assertNotNull(list.get(0).getUrbanPropertyDetail());
        assertNotNull(list.get(0).getRuralPropertyDetail());
    }

    @Test
    @DisplayName("findPropertiesByUserUuids groups by user uuid")
    @SuppressWarnings("unchecked")
    void findPropertiesByUserUuids_Groups() throws Exception {
        ResultSet rs = mockUserPropertyRow();
        when(namedParameterJdbcTemplate.query(anyString(), anyMap(), any(RowMapper.class)))
                .thenAnswer(inv -> List.of(((RowMapper<UserProperty>) inv.getArgument(2)).mapRow(rs, 0)));

        Map<String, List<UserProperty>> grouped =
                repository.findPropertiesByUserUuids(List.of("user-1"), true);

        assertEquals(1, grouped.get("user-1").size());
    }

    @Test
    @DisplayName("findPropertiesByUserUuids returns empty map on failure")
    void findPropertiesByUserUuids_DbError() {
        when(namedParameterJdbcTemplate.query(anyString(), anyMap(), any(RowMapper.class)))
                .thenThrow(new RuntimeException("fail"));

        assertTrue(repository.findPropertiesByUserUuids(List.of("u1"), true).isEmpty());
        assertTrue(repository.findPropertiesByUserUuids(Collections.emptyList(), true).isEmpty());
    }

    @Test
    @DisplayName("updatePropertyStatus deactivates owners and republishes property")
    void updatePropertyStatus_Success() throws Exception {
        ResultSet propRs = mockUserPropertyRow();
        ResultSet ownerRs = mock(ResultSet.class);
        when(ownerRs.getString("id")).thenReturn("o-1");
        when(ownerRs.getString("property_id")).thenReturn("prop-1");
        when(ownerRs.getString("tenant_id")).thenReturn("pg.citya");
        when(ownerRs.getString("owner_type")).thenReturn("INDIVIDUAL");
        when(ownerRs.getString("user_uuid")).thenReturn("user-1");
        when(ownerRs.getBoolean("active")).thenReturn(true);
        when(ownerRs.getString("additional_details")).thenReturn(null);
        when(ownerRs.getString("created_by")).thenReturn("c");
        when(ownerRs.getLong("created_time")).thenReturn(1L);
        when(ownerRs.getString("last_modified_by")).thenReturn("m");
        when(ownerRs.getLong("last_modified_time")).thenReturn(2L);

        when(namedParameterJdbcTemplate.query(anyString(), anyMap(), any(RowMapper.class)))
                .thenAnswer(inv -> {
                    String sql = inv.getArgument(0);
                    RowMapper<?> mapper = inv.getArgument(2);
                    if (sql.contains("ug_user_property_owner")) {
                        return List.of(((RowMapper<PropertyOwner>) mapper).mapRow(ownerRs, 0));
                    }
                    return List.of(((RowMapper<UserProperty>) mapper).mapRow(propRs, 0));
                });

        boolean updated = repository.updatePropertyStatus("prop-1", "user-1", "INACTIVE", "actor-1");

        assertTrue(updated);
        verify(kafkaProducer).push(eq("topic-prop"), anyMap());
    }

    @Test
    @DisplayName("updatePropertyStatus returns false when property missing or user mismatch")
    void updatePropertyStatus_FalseBranches() {
        assertFalse(repository.updatePropertyStatus("", "user-1", "INACTIVE", "a"));
        when(namedParameterJdbcTemplate.query(anyString(), anyMap(), any(RowMapper.class)))
                .thenReturn(Collections.emptyList());
        assertFalse(repository.updatePropertyStatus("prop-x", "user-1", "INACTIVE", "a"));
    }

    private ResultSet mockUserPropertyRow() throws Exception {
        ResultSet rs = mock(ResultSet.class);
        when(rs.getString("r_property_record_id")).thenReturn("r-rec");
        when(rs.getString("r_property_id")).thenReturn("RID");
        when(rs.getString("r_tenant_id")).thenReturn("pg.citya");
        when(rs.getString("r_gram_panchayat")).thenReturn("GP");
        when(rs.getString("r_village_name")).thenReturn("V");
        when(rs.getString("r_ward_number")).thenReturn("1");
        when(rs.getString("r_property_address")).thenReturn("A");
        when(rs.getString("r_property_type")).thenReturn("H");
        when(rs.getString("r_property_usage")).thenReturn("R");
        when(rs.getString("r_survey_number")).thenReturn("S");
        when(rs.getString("r_created_by")).thenReturn("c");
        when(rs.getLong("r_created_time")).thenReturn(1L);
        when(rs.getString("r_last_modified_by")).thenReturn("m");
        when(rs.getLong("r_last_modified_time")).thenReturn(2L);
        when(rs.getString("u_property_record_id")).thenReturn("u-rec");
        when(rs.getString("u_tenant_id")).thenReturn("pg.citya");
        when(rs.getString("u_upyog_property_id")).thenReturn("PB-PT");
        when(rs.getBigDecimal("u_property_tax_amount")).thenReturn(new BigDecimal("100"));
        when(rs.getString("u_urban_address")).thenReturn("Urban addr");
        when(rs.getString("u_created_by")).thenReturn("c");
        when(rs.getLong("u_created_time")).thenReturn(1L);
        when(rs.getString("u_last_modified_by")).thenReturn("m");
        when(rs.getLong("u_last_modified_time")).thenReturn(2L);
        when(rs.getString("p_document_id")).thenReturn(null);
        when(rs.getString("p_additional_details")).thenReturn("{invalid");
        when(rs.getString("p_id")).thenReturn("prop-1");
        when(rs.getString("p_user_uuid")).thenReturn("user-1");
        when(rs.getString("p_tenant_id")).thenReturn("pg.citya");
        when(rs.getString("p_locality_type")).thenReturn("URBAN");
        when(rs.getString("p_ownership_type")).thenReturn("INDIVIDUAL");
        when(rs.getBoolean("p_declaration_confirmed")).thenReturn(false);
        when(rs.getString("p_status")).thenReturn("ACTIVE");
        when(rs.getString("p_created_by")).thenReturn("c");
        when(rs.getLong("p_created_time")).thenReturn(1L);
        when(rs.getString("p_last_modified_by")).thenReturn("m");
        when(rs.getLong("p_last_modified_time")).thenReturn(2L);
        return rs;
    }
}