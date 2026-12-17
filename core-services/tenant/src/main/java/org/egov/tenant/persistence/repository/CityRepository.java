package org.egov.tenant.persistence.repository;

import org.egov.tenant.domain.model.City;
import org.egov.tenant.persistence.entity.CityColumnNames;
import org.egov.tenant.persistence.rowmapper.CityRowMapper;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.HashMap;
import java.util.Map;

@Repository
public class CityRepository {

    private static final String insertQuery = "INSERT INTO city(id, name, localname, districtcode, districtname, regionname, longitude, latitude, tenantcode, ulbgrade, createdby, createddate, lastmodifiedby, lastmodifieddate,shapefilelocation,captcha,code) " +
        "VALUES (nextval('seq_city'), :name, :localname, :districtcode, :districtname, :regionname, :longitude, :latitude, :tenantcode, :ulbgrade, :createdby, :createddate, :lastmodifiedby, :lastmodifieddate,:shapefilelocation, :captcha, :code)";

    private static final String updateQuery = "update city set  name =:name, localname = :localname, districtcode = :districtcode, districtname = :districtname, regionname = :regionname, longitude = :longitude, latitude =:latitude, ulbgrade = :ulbgrade, "
    		+ " lastmodifiedby =:lastmodifiedby, lastmodifieddate =:lastmodifieddate, shapefilelocation=:shapefilelocation, captcha = :captcha, code = :code"
            + " where tenantcode = :tenantcode ";

    private static final String selectQuery = "SELECT * FROM city WHERE tenantcode = :tenantcode";

    private final NamedParameterJdbcTemplate namedParameterJdbcTemplate;

    public CityRepository(NamedParameterJdbcTemplate namedParameterJdbcTemplate) {
        this.namedParameterJdbcTemplate = namedParameterJdbcTemplate;
    }

    public City save(City city, String tenantCode) {
        namedParameterJdbcTemplate.update(insertQuery, cityMutationParameters(city, tenantCode));
        return city;
    }

    public City update(City city, String tenantCode) {
        namedParameterJdbcTemplate.update(updateQuery, cityUpdateParameters(city, tenantCode));
        return city;
    }

    public City find(String tenantCode) {
        Map<String, Object> parameterMap = new HashMap<>();
        parameterMap.put(CityColumnNames.tenantCode, tenantCode);
        return namedParameterJdbcTemplate.query(selectQuery, parameterMap, new CityRowMapper()).get(0).toDomain();
    }

    private static Map<String, Object> cityMutationParameters(City city, String tenantCode) {
        Map<String, Object> parametersMap = new HashMap<>();
        parametersMap.put(CityColumnNames.name, city.getName());
        parametersMap.put(CityColumnNames.localName, city.getLocalName());
        parametersMap.put(CityColumnNames.districtCode, city.getDistrictCode());
        parametersMap.put(CityColumnNames.districtName, city.getDistrictName());
        parametersMap.put(CityColumnNames.regionName, city.getRegionName());
        parametersMap.put(CityColumnNames.longitude, city.getLongitude());
        parametersMap.put(CityColumnNames.latitude, city.getLatitude());
        parametersMap.put(CityColumnNames.ulbGrade, city.getUlbGrade());
        parametersMap.put(CityColumnNames.tenantCode, tenantCode);
        parametersMap.put(CityColumnNames.createdBy, city.getCreatedBy());
        parametersMap.put(CityColumnNames.createdDate, city.getCreatedDate());
        parametersMap.put(CityColumnNames.lastModifiedBy, city.getLastModifiedBy());
        parametersMap.put(CityColumnNames.lastModifiedDate, city.getLastModifiedDate());
        parametersMap.put(CityColumnNames.shapeFileLocation, city.getShapeFileLocation());
        parametersMap.put(CityColumnNames.captcha, city.getCaptcha());
        parametersMap.put(CityColumnNames.code, city.getCode());
        return parametersMap;
    }

    private static Map<String, Object> cityUpdateParameters(City city, String tenantCode) {
        Map<String, Object> parametersMap = new HashMap<>();
        parametersMap.put(CityColumnNames.name, city.getName());
        parametersMap.put(CityColumnNames.localName, city.getLocalName());
        parametersMap.put(CityColumnNames.districtCode, city.getDistrictCode());
        parametersMap.put(CityColumnNames.districtName, city.getDistrictName());
        parametersMap.put(CityColumnNames.regionName, city.getRegionName());
        parametersMap.put(CityColumnNames.longitude, city.getLongitude());
        parametersMap.put(CityColumnNames.latitude, city.getLatitude());
        parametersMap.put(CityColumnNames.ulbGrade, city.getUlbGrade());
        parametersMap.put(CityColumnNames.lastModifiedBy, city.getLastModifiedBy());
        parametersMap.put(CityColumnNames.lastModifiedDate, city.getLastModifiedDate());
        parametersMap.put(CityColumnNames.shapeFileLocation, city.getShapeFileLocation());
        parametersMap.put(CityColumnNames.captcha, city.getCaptcha());
        parametersMap.put(CityColumnNames.code, city.getCode());
        parametersMap.put(CityColumnNames.tenantCode, tenantCode);
        return parametersMap;
    }
}