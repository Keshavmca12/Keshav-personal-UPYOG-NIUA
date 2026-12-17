package org.egov.tenant.persistence.rowmapper;

import org.egov.tenant.persistence.entity.City;
import org.egov.tenant.persistence.entity.CityColumnNames;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.runners.MockitoJUnitRunner;

import java.sql.ResultSet;
import java.sql.Timestamp;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@RunWith(MockitoJUnitRunner.class)
public class CityRowMapperTest {

    @Mock
    ResultSet resultSet;

    @Test
    public void test_should_map_result_set_to_entity() throws Exception {
        Timestamp timestamp = Timestamp.valueOf("1990-07-23 00:00:00");

        when(resultSet.getLong(CityColumnNames.id)).thenReturn(1L);
        when(resultSet.getString(CityColumnNames.name)).thenReturn("Bengaluru");
        when(resultSet.getString(CityColumnNames.localName)).thenReturn("local name");
        when(resultSet.getString(CityColumnNames.districtCode)).thenReturn("district code");
        when(resultSet.getString(CityColumnNames.districtName)).thenReturn("district name");
        when(resultSet.getString(CityColumnNames.regionName)).thenReturn("region name");
        when(resultSet.getDouble(CityColumnNames.longitude)).thenReturn(35.234);
        when(resultSet.getDouble(CityColumnNames.latitude)).thenReturn(75.234);
        when(resultSet.getString(CityColumnNames.tenantCode)).thenReturn("AP.GUNTOOR");
        when(resultSet.getString(CityColumnNames.ulbGrade)).thenReturn("Municipality");
        when(resultSet.getTimestamp(CityColumnNames.createdDate)).thenReturn(timestamp);
        when(resultSet.getLong(CityColumnNames.createdBy)).thenReturn(1L);
        when(resultSet.getTimestamp(CityColumnNames.lastModifiedDate)).thenReturn(timestamp);
        when(resultSet.getLong(CityColumnNames.lastModifiedBy)).thenReturn(1L);
        when(resultSet.getString(CityColumnNames.shapeFileLocation)).thenReturn("shapeFileLocation");
        when(resultSet.getString(CityColumnNames.captcha)).thenReturn("captcha");
        when(resultSet.getString(CityColumnNames.code)).thenReturn("1016");

        CityRowMapper cityRowMapper = new CityRowMapper();

        City city = cityRowMapper.mapRow(resultSet, 1);

        assertThat(city.getId()).isEqualTo(1);
        assertThat(city.getName()).isEqualTo("Bengaluru");
        assertThat(city.getLocalName()).isEqualTo("local name");
        assertThat(city.getDistrictCode()).isEqualTo("district code");
        assertThat(city.getDistrictName()).isEqualTo("district name");
        assertThat(city.getRegionName()).isEqualTo("region name");
        assertThat(city.getLongitude()).isEqualTo(35.234);
        assertThat(city.getLatitude()).isEqualTo(75.234);
        assertThat(city.getTenantCode()).isEqualTo("AP.GUNTOOR");
        assertThat(city.getUlbGrade()).isEqualTo("Municipality");
        assertThat(city.getCreatedDate()).isEqualTo(timestamp);
        assertThat(city.getCreatedBy()).isEqualTo(1L);
        assertThat(city.getLastModifiedDate()).isEqualTo(timestamp);
        assertThat(city.getLastModifiedBy()).isEqualTo(1L);
        assertThat(city.getShapeFileLocation()).isEqualTo("shapeFileLocation");
        assertThat(city.getCaptcha()).isEqualTo("captcha");
        assertThat(city.getCode()).isEqualTo("1016");
    }
}