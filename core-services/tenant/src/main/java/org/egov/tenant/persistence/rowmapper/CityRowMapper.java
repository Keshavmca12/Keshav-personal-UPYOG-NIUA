package org.egov.tenant.persistence.rowmapper;

import org.egov.tenant.persistence.entity.City;
import org.egov.tenant.persistence.entity.CityColumnNames;
import org.springframework.jdbc.core.RowMapper;

import java.sql.ResultSet;
import java.sql.SQLException;

public class CityRowMapper implements RowMapper<City> {

    @Override
    public City mapRow(ResultSet resultSet, int i) throws SQLException {
        return City.builder()
                .id(resultSet.getLong(CityColumnNames.id))
                .name(resultSet.getString(CityColumnNames.name))
                .localName(resultSet.getString(CityColumnNames.localName))
                .districtCode(resultSet.getString(CityColumnNames.districtCode))
                .districtName(resultSet.getString(CityColumnNames.districtName))
                .latitude(resultSet.getDouble(CityColumnNames.latitude))
                .longitude(resultSet.getDouble(CityColumnNames.longitude))
                .tenantCode(resultSet.getString(CityColumnNames.tenantCode))
                .regionName(resultSet.getString(CityColumnNames.regionName))
                .ulbGrade(resultSet.getString(CityColumnNames.ulbGrade))
                .createdBy(resultSet.getLong(CityColumnNames.createdBy))
                .createdDate(resultSet.getTimestamp(CityColumnNames.createdDate))
                .lastModifiedBy(resultSet.getLong(CityColumnNames.lastModifiedBy))
                .lastModifiedDate(resultSet.getTimestamp(CityColumnNames.lastModifiedDate))
                .shapeFileLocation(resultSet.getString(CityColumnNames.shapeFileLocation))
                .captcha(resultSet.getString(CityColumnNames.captcha))
                .code(resultSet.getString(CityColumnNames.code))
                .build();
    }
}