package org.egov.tenant.persistence.repository;

import org.egov.tenant.domain.model.City;
import org.egov.tenant.persistence.entity.CityColumnNames;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.ResultSetExtractor;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.context.junit4.SpringRunner;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@RunWith(SpringRunner.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
public class CityRepositoryTest {

    private CityRepository cityRepository;

    @Autowired
    private NamedParameterJdbcTemplate namedParameterJdbcTemplate;

    @Before
    public void setUp() {
        cityRepository = new CityRepository(namedParameterJdbcTemplate);
    }

    @Test
    @Sql(scripts = {"/sql/clearCity.sql", "/sql/clearTenant.sql", "/sql/insertTenantData.sql"})
    public void test_should_create_city() {
        City city = City.builder()
            .name("Bengaluru")
            .localName("local name")
            .districtCode("AB")
            .districtName("district")
            .regionName("region name")
            .ulbGrade("municipality")
            .longitude(35.345)
            .latitude(75.234)
            .shapeFileLocation("shapeFileLocation")
            .captcha("captcha")
            .code("code")
            .build();

        cityRepository.save(city, "AP.KURNOOL");

        List<Map<String, Object>> result = namedParameterJdbcTemplate.query("SELECT * FROM city", new CityResultExtractor());

        Map<String, Object> row = result.get(0);
        assertThat(row).containsEntry(CityColumnNames.id, 1L);
        assertThat(row).containsEntry(CityColumnNames.name, "Bengaluru");
        assertThat(row).containsEntry(CityColumnNames.localName, "local name");
        assertThat(row).containsEntry(CityColumnNames.districtCode, "AB");
        assertThat(row).containsEntry(CityColumnNames.districtName, "district");
        assertThat(row).containsEntry(CityColumnNames.regionName, "region name");
        assertThat(row).containsEntry(CityColumnNames.ulbGrade, "municipality");
        assertThat(row).containsEntry(CityColumnNames.shapeFileLocation, "shapeFileLocation");
        assertThat(row).containsEntry(CityColumnNames.captcha, "captcha");
        assertThat(row).containsEntry(CityColumnNames.code, "code");
    }

    @Test
    @Sql(scripts = {"/sql/clearCity.sql", "/sql/clearTenant.sql", "/sql/insertTenantData.sql", "/sql/insertCityData.sql", "/sql/updateCityData.sql"})
    public void test_should_retrieve_city() {
        City city = cityRepository.find("AP.KURNOOL");
        Timestamp expectedDate = Timestamp.valueOf("1990-07-23 00:00:00");

        assertThat(city.getId()).isEqualTo(1L);
        assertThat(city.getName()).isEqualTo("Bengaluru");
        assertThat(city.getLocalName()).isEqualTo("localname");
        assertThat(city.getDistrictCode()).isEqualTo("ABC");
        assertThat(city.getDistrictName()).isEqualTo("Udupi");
        assertThat(city.getRegionName()).isEqualTo("Region");
        assertThat(city.getLongitude()).isEqualTo(34.567);
        assertThat(city.getLatitude()).isEqualTo(74.566);
        assertThat(city.getTenantCode()).isEqualTo("AP.KURNOOL");
        assertThat(city.getUlbGrade()).isEqualTo("Municipality");
        assertThat(city.getCreatedBy()).isEqualTo(1L);
        assertThat(city.getCreatedDate()).isEqualTo(expectedDate);
        assertThat(city.getLastModifiedBy()).isEqualTo(1L);
        assertThat(city.getShapeFileLocation()).isEqualTo("shapeFileLocation");
        assertThat(city.getCaptcha()).isEqualTo("captcha");
        assertThat(city.getCode()).isEqualTo("1016");
    }

    class CityResultExtractor implements ResultSetExtractor<List<Map<String, Object>>> {
        @Override
        public List<Map<String, Object>> extractData(ResultSet resultSet) throws SQLException, DataAccessException {
            List<Map<String, Object>> rows = new ArrayList<>();
            while (resultSet.next()) {
                Map<String, Object> row = new HashMap<>();
                row.put(CityColumnNames.id, resultSet.getLong(CityColumnNames.id));
                row.put(CityColumnNames.name, resultSet.getString(CityColumnNames.name));
                row.put(CityColumnNames.localName, resultSet.getString(CityColumnNames.localName));
                row.put(CityColumnNames.districtCode, resultSet.getString(CityColumnNames.districtCode));
                row.put(CityColumnNames.districtName, resultSet.getString(CityColumnNames.districtName));
                row.put(CityColumnNames.regionName, resultSet.getString(CityColumnNames.regionName));
                row.put(CityColumnNames.longitude, resultSet.getDouble(CityColumnNames.longitude));
                row.put(CityColumnNames.latitude, resultSet.getDouble(CityColumnNames.latitude));
                row.put(CityColumnNames.tenantCode, resultSet.getString(CityColumnNames.tenantCode));
                row.put(CityColumnNames.ulbGrade, resultSet.getString(CityColumnNames.ulbGrade));
                row.put(CityColumnNames.createdBy, resultSet.getLong(CityColumnNames.createdBy));
                row.put(CityColumnNames.createdDate, resultSet.getString(CityColumnNames.createdDate));
                row.put(CityColumnNames.lastModifiedBy, resultSet.getLong(CityColumnNames.lastModifiedBy));
                row.put(CityColumnNames.lastModifiedDate, resultSet.getString(CityColumnNames.lastModifiedDate));
                row.put(CityColumnNames.shapeFileLocation, resultSet.getString(CityColumnNames.shapeFileLocation));
                row.put(CityColumnNames.captcha, resultSet.getString(CityColumnNames.captcha));
                row.put(CityColumnNames.code, resultSet.getString(CityColumnNames.code));
                rows.add(row);
            }
            return rows;
        }
    }

    @Test
    @Sql(scripts = {"/sql/clearCity.sql", "/sql/clearTenant.sql", "/sql/insertTenantData.sql", "/sql/insertCityData.sql"})
    public void test_should_update_city() {
        City city = City.builder()
            .name("Hyderabad")
            .localName("local name1")
            .districtCode("AB")
            .districtName("district")
            .regionName("region name")
            .ulbGrade("municipality")
            .longitude(35.345)
            .latitude(75.234)
            .shapeFileLocation("shapeFileLocation")
            .captcha("captcha")
            .code("code")
            .build();

        cityRepository.update(city, "AP.KURNOOL");

        List<Map<String, Object>> result = namedParameterJdbcTemplate.query("SELECT * FROM city", new CityResultExtractor());

        Map<String, Object> row = result.get(0);
        assertThat(row).containsEntry(CityColumnNames.id, 1L);
        assertThat(row).containsEntry(CityColumnNames.name, "Hyderabad");
        assertThat(row).containsEntry(CityColumnNames.localName, "local name1");
        assertThat(row).containsEntry(CityColumnNames.districtCode, "AB");
        assertThat(row).containsEntry(CityColumnNames.districtName, "district");
        assertThat(row).containsEntry(CityColumnNames.regionName, "region name");
        assertThat(row).containsEntry(CityColumnNames.ulbGrade, "municipality");
        assertThat(row.get(CityColumnNames.shapeFileLocation)).isNotNull();
        assertThat(row.get(CityColumnNames.captcha)).isNotNull();
        assertThat(row.get(CityColumnNames.code)).isNotNull();
    }
}