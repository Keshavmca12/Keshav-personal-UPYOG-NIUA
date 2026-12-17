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
import org.upyog.family.domain.model.asset.UserVehicle;
import org.upyog.family.persistence.builder.UserVehicleQueryBuilder;
import org.upyog.family.util.KafkaProducer;
import org.upyog.family.web.contract.asset.VehicleSearchCriteria;

import java.sql.ResultSet;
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
 * Extended branch coverage tests for {@link UserVehicleRepository}.
 */
@ExtendWith(MockitoExtension.class)
class UserVehicleRepositoryExtendedTest {

    @Mock
    private NamedParameterJdbcTemplate namedParameterJdbcTemplate;

    @Mock
    private KafkaProducer kafkaProducer;

    private UserVehicleRepository repository;

    @BeforeEach
    void setUp() {
        FamilyConfiguration configuration = FamilyConfiguration.builder()
                .saveAssetVehicleTopic("topic-vehicle")
                .assetSearchDefaultLimit(20)
                .assetSearchMaxLimit(100)
                .assetSearchDefaultOffset(0)
                .build();
        repository = new UserVehicleRepository(
                namedParameterJdbcTemplate,
                new ObjectMapper(),
                new UserVehicleQueryBuilder(configuration),
                kafkaProducer,
                configuration);
    }

    @Test
    @DisplayName("saveVehicle deduplicates by vehicle number and normalizes epoch purchase date")
    void saveVehicle_DedupAndDate() {
        when(namedParameterJdbcTemplate.query(
                eq(UserVehicleQueryBuilder.SELECT_ACTIVE_VEHICLE_ID_BY_USER_AND_NUMBER_SQL), anyMap(), any(RowMapper.class)))
                .thenReturn(List.of("veh-existing"));

        UserVehicle vehicle = UserVehicle.builder()
                .userUuid("user-1")
                .vehicleNumber("PB01AB1234")
                .purchaseDate("1700000000000")
                .build();

        repository.saveVehicle(vehicle);

        assertEquals("veh-existing", vehicle.getId());
        assertNotNull(vehicle.getPurchaseDate());
        verify(kafkaProducer).push(eq("topic-vehicle"), anyMap());
    }

    @Test
    @DisplayName("saveVehicle regenerates id when foreign owner detected")
    void saveVehicle_ForeignId() {
        when(namedParameterJdbcTemplate.query(
                eq(UserVehicleQueryBuilder.SELECT_VEHICLE_USER_UUID_BY_ID_SQL), anyMap(), any(RowMapper.class)))
                .thenReturn(List.of("other-user"));

        UserVehicle vehicle = UserVehicle.builder().id("veh-x").userUuid("user-1").build();
        repository.saveVehicle(vehicle);
        assertFalse("veh-x".equals(vehicle.getId()));
    }

    @Test
    @DisplayName("findVehicleById and searchVehicles map JDBC rows")
    @SuppressWarnings("unchecked")
    void findAndSearch_MapRows() throws Exception {
        ResultSet rs = mock(ResultSet.class);
        when(rs.getString("v_id")).thenReturn("veh-1");
        when(rs.getString("v_user_uuid")).thenReturn("user-1");
        when(rs.getString("v_tenant_id")).thenReturn("pg.citya");
        when(rs.getString("v_vehicle_number")).thenReturn("PB01AB9999");
        when(rs.getString("v_vehicle_type")).thenReturn("4_WHEELER");
        when(rs.getString("v_maker_model")).thenReturn("Model");
        when(rs.getString("v_fuel_type")).thenReturn("PETROL");
        when(rs.getString("v_category")).thenReturn("LMV");
        when(rs.getDate("v_purchase_date")).thenReturn(java.sql.Date.valueOf("2020-01-01"));
        when(rs.getString("v_rc_doc_id")).thenReturn("doc-rc");
        when(rs.getString("v_additional_details")).thenReturn("{}");
        when(rs.getString("v_status")).thenReturn("ACTIVE");
        when(rs.getObject("v_is_verified")).thenReturn(false);
        when(rs.getBoolean("v_is_verified")).thenReturn(false);
        when(rs.getString("v_validation_source")).thenReturn("VAHAN");
        when(rs.getString("v_created_by")).thenReturn("c");
        when(rs.getLong("v_created_time")).thenReturn(1L);
        when(rs.getString("v_last_modified_by")).thenReturn("m");
        when(rs.getObject("v_last_modified_time")).thenReturn(2L);
        when(rs.getLong("v_last_modified_time")).thenReturn(2L);

        when(namedParameterJdbcTemplate.query(anyString(), anyMap(), any(RowMapper.class)))
                .thenAnswer(inv -> List.of(((RowMapper<UserVehicle>) inv.getArgument(2)).mapRow(rs, 0)));

        assertNotNull(repository.findVehicleById("veh-1"));
        assertEquals(1, repository.searchVehicles(VehicleSearchCriteria.builder().userUuid("user-1").build()).size());
    }

    @Test
    @DisplayName("saveVehicle normalizes dd-MM-yyyy purchase date")
    void saveVehicle_DateFormat() {
        UserVehicle v = UserVehicle.builder().userUuid("user-1").purchaseDate("15-05-2020").build();
        repository.saveVehicle(v);
        assertEquals("2020-05-15", v.getPurchaseDate());
    }

    @Test
    @DisplayName("findVehicleById returns null on database error")
    void findVehicleById_Error() {
        when(namedParameterJdbcTemplate.query(anyString(), anyMap(), any(RowMapper.class)))
                .thenThrow(new RuntimeException("db"));
        assertNull(repository.findVehicleById("veh-x"));
    }

    @Test
    @DisplayName("lookup helpers return null or empty on blank input and failures")
    void lookupHelpers() {
        assertNull(repository.findVehicleIdByUserAndNumber(null, "x"));
        assertNull(repository.findActiveOwnerByVehicleNumber(null));
        when(namedParameterJdbcTemplate.query(anyString(), anyMap(), any(RowMapper.class)))
                .thenThrow(new RuntimeException("db"));
        assertNull(repository.findUserUuidByVehicleId("id"));
        assertTrue(repository.findVehiclesByUserUuids(List.of("u"), true).isEmpty());
    }
}