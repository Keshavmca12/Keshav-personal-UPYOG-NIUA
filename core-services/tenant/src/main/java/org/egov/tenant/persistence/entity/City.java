package org.egov.tenant.persistence.entity;

import lombok.Builder;
import lombok.Getter;

import java.util.Date;

@Getter
@Builder
public class City {

    /**
     * @deprecated use {@link CityColumnNames} for JDBC column keys
     */
    @Deprecated
    public static final String ID = CityColumnNames.id;
    @Deprecated
    public static final String NAME = CityColumnNames.name;
    @Deprecated
    public static final String LOCAL_NAME = CityColumnNames.localName;
    @Deprecated
    public static final String DISTRICT_CODE = CityColumnNames.districtCode;
    @Deprecated
    public static final String DISTRICT_NAME = CityColumnNames.districtName;
    @Deprecated
    public static final String REGION_NAME = CityColumnNames.regionName;
    @Deprecated
    public static final String LONGITUDE = CityColumnNames.longitude;
    @Deprecated
    public static final String LATITUDE = CityColumnNames.latitude;
    @Deprecated
    public static final String ULB_GRADE = CityColumnNames.ulbGrade;
    @Deprecated
    public static final String TENANT_CODE = CityColumnNames.tenantCode;
    @Deprecated
    public static final String CREATED_BY = CityColumnNames.createdBy;
    @Deprecated
    public static final String CREATED_DATE = CityColumnNames.createdDate;
    @Deprecated
    public static final String LAST_MODIFIED_BY = CityColumnNames.lastModifiedBy;
    @Deprecated
    public static final String LAST_MODIFIED_DATE = CityColumnNames.lastModifiedDate;
    @Deprecated
    public static final String SHAPEFILE_LOCATION = CityColumnNames.shapeFileLocation;
    @Deprecated
    public static final String CAPTCHA = CityColumnNames.captcha;
    @Deprecated
    public static final String CODE = CityColumnNames.code;

    private Long id;
    private String name;
    private String localName;
    private String districtCode;
    private String districtName;
    private String regionName;
    private Double longitude;
    private Double latitude;
    private String tenantCode;
    private String ulbGrade;
    private Long createdBy;
    private Date createdDate;
    private Long lastModifiedBy;
    private Date lastModifiedDate;
    private String shapeFileLocation;
    private String captcha;
    private String code;

    public org.egov.tenant.domain.model.City toDomain() {
        return org.egov.tenant.domain.model.City.builder()
            .id(id)
            .name(name)
            .localName(localName)
            .districtCode(districtCode)
            .districtName(districtName)
            .regionName(regionName)
            .longitude(longitude)
            .latitude(latitude)
            .tenantCode(tenantCode)
            .ulbGrade(ulbGrade)
            .createdBy(createdBy)
            .createdDate(createdDate)
            .lastModifiedBy(lastModifiedBy)
            .lastModifiedDate(lastModifiedDate)
            .shapeFileLocation(shapeFileLocation)
            .captcha(captcha)
            .code(code)
            .build();
    }
}