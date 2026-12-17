package org.egov.tenant.persistence.repository;


import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.egov.tenant.domain.model.City;
import org.egov.tenant.domain.model.TenantSearchCriteria;
import org.egov.tenant.persistence.entity.Tenant;
import org.egov.tenant.persistence.entity.TenantColumnNames;
import org.egov.tenant.persistence.rowmapper.TenantRowMapper;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.support.rowset.SqlRowSet;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;

@Repository
public class TenantRepository {
    private static final String TENANT_BASE_QUERY = "SELECT distinct id, code, name, description, domainurl, logoid, imageid, type, createdby, createddate, lastmodifiedby, lastmodifieddate,twitterurl,facebookurl,emailid,address,contactnumber,helplinenumber from tenant ";

    private static final String INSERT_QUERY = "INSERT INTO tenant (id, code, name, description, domainurl, logoid, imageid, type, createdby, createddate, lastmodifiedby, lastmodifieddate,twitterurl,facebookurl,emailid,address,contactnumber,helplinenumber) " +
        "VALUES (nextval('seq_tenant'), :code, :name, :description, :domainurl, :logoid, :imageid, :type, :createdby, :createddate, :lastmodifiedby, :lastmodifieddate, :twitterurl, :facebookurl,:emailid,:address,:contactnumber,:helplinenumber)";

    private static final String UPDATE_QUERY = "update tenant set name = :name, description = :description ,  domainurl = :domainurl, logoid = :logoid, imageid = :imageid, type = :type, lastmodifiedby = :lastmodifiedby, lastmodifieddate = :lastmodifieddate,twitterurl = :twitterurl,facebookurl = :facebookurl ,emailid = :emailid,address = :address ,contactnumber = :contactnumber,helplinenumber=:helplinenumber " +
            " where code = :code";

    private static final String COUNT_WITH_TENANT_CODE_QUERY = "SELECT COUNT(id) as count FROM tenant WHERE code = :code";

    private final NamedParameterJdbcTemplate namedParameterJdbcTemplate;
    private final CityRepository cityRepository;

    public TenantRepository(CityRepository cityRepository, NamedParameterJdbcTemplate namedParameterJdbcTemplate) {
        this.cityRepository = cityRepository;
        this.namedParameterJdbcTemplate = namedParameterJdbcTemplate;
    }

    public List<org.egov.tenant.domain.model.Tenant> find(TenantSearchCriteria tenantSearchCriteria) {
        final List<Tenant> tenants;
        if (CollectionUtils.isEmpty(tenantSearchCriteria.getTenantCodes())) {
            tenants = getAllTenants();
        } else {
            tenants = getTenantsForGivenCodes(tenantSearchCriteria);
        }

        return tenants.stream()
            .map(Tenant::toDomain)
            .map(this::getCityForTenant)
            .collect(Collectors.toList());
    }

    private List<Tenant> getAllTenants() {
        return namedParameterJdbcTemplate.query(TENANT_BASE_QUERY, new TenantRowMapper());
    }

    private List<Tenant> getTenantsForGivenCodes(TenantSearchCriteria tenantSearchCriteria) {
        Map<String, Object> parametersMap = new HashMap<>();
        parametersMap.put(TenantColumnNames.code, tenantSearchCriteria.getTenantCodes());
        return namedParameterJdbcTemplate.query(TENANT_BASE_QUERY + " WHERE code in (:code) ORDER BY ID", parametersMap,
                new TenantRowMapper());
    }

    private org.egov.tenant.domain.model.Tenant getCityForTenant(org.egov.tenant.domain.model.Tenant tenant) {
        City city = cityRepository.find(tenant.getCode());
        tenant.setCity(city);
        return tenant;
    }

    @Transactional
    public org.egov.tenant.domain.model.Tenant save(final org.egov.tenant.domain.model.Tenant tenant) {
        namedParameterJdbcTemplate.update(INSERT_QUERY, saveParameters(tenant));
        cityRepository.save(tenant.getCity(), tenant.getCode());
        return tenant;
    }

    @Transactional
    public org.egov.tenant.domain.model.Tenant update(final org.egov.tenant.domain.model.Tenant tenant) {
        namedParameterJdbcTemplate.update(UPDATE_QUERY, updateParameters(tenant));
        cityRepository.update(tenant.getCity(), tenant.getCode());
        return tenant;
    }

    public Long isTenantPresent(String tenantCode) {
        Map<String, Object> parameterMap = new HashMap<>();
        parameterMap.put(TenantColumnNames.code, tenantCode);

        SqlRowSet sqlRowSet = namedParameterJdbcTemplate.queryForRowSet(COUNT_WITH_TENANT_CODE_QUERY, parameterMap);
        sqlRowSet.next();
        return sqlRowSet.getLong("count");
    }

    private static Map<String, Object> saveParameters(org.egov.tenant.domain.model.Tenant tenant) {
        Map<String, Object> parametersMap = new HashMap<>();
        parametersMap.put(TenantColumnNames.code, tenant.getCode());
        parametersMap.put(TenantColumnNames.name, tenant.getName());
        parametersMap.put(TenantColumnNames.description, tenant.getDescription());
        parametersMap.put(TenantColumnNames.domainUrl, tenant.getDomainUrl());
        parametersMap.put(TenantColumnNames.logoId, tenant.getLogoId());
        parametersMap.put(TenantColumnNames.imageId, tenant.getImageId());
        parametersMap.put(TenantColumnNames.type, tenant.getType().toString());
        parametersMap.put(TenantColumnNames.createdBy, 1L);
        parametersMap.put(TenantColumnNames.createdDate, new Date());
        parametersMap.put(TenantColumnNames.lastModifiedBy, 1L);
        parametersMap.put(TenantColumnNames.lastModifiedDate, new Date());
        parametersMap.put(TenantColumnNames.twitterUrl, tenant.getTwitterUrl());
        parametersMap.put(TenantColumnNames.facebookUrl, tenant.getFacebookUrl());
        parametersMap.put(TenantColumnNames.address, tenant.getAddress());
        parametersMap.put(TenantColumnNames.contactNumber, tenant.getContactNumber());
        parametersMap.put(TenantColumnNames.helplineNumber, tenant.getHelpLineNumber());
        parametersMap.put(TenantColumnNames.emailId, tenant.getEmailId());
        return parametersMap;
    }

    private static Map<String, Object> updateParameters(org.egov.tenant.domain.model.Tenant tenant) {
        Map<String, Object> parametersMap = new HashMap<>();
        parametersMap.put(TenantColumnNames.name, tenant.getName());
        parametersMap.put(TenantColumnNames.description, tenant.getDescription());
        parametersMap.put(TenantColumnNames.domainUrl, tenant.getDomainUrl());
        parametersMap.put(TenantColumnNames.logoId, tenant.getLogoId());
        parametersMap.put(TenantColumnNames.imageId, tenant.getImageId());
        parametersMap.put(TenantColumnNames.type, tenant.getType().toString());
        parametersMap.put(TenantColumnNames.lastModifiedBy, 1L);
        parametersMap.put(TenantColumnNames.lastModifiedDate, new Date());
        parametersMap.put(TenantColumnNames.twitterUrl, tenant.getTwitterUrl());
        parametersMap.put(TenantColumnNames.facebookUrl, tenant.getFacebookUrl());
        parametersMap.put(TenantColumnNames.emailId, tenant.getEmailId());
        parametersMap.put(TenantColumnNames.address, tenant.getAddress());
        parametersMap.put(TenantColumnNames.contactNumber, tenant.getContactNumber());
        parametersMap.put(TenantColumnNames.helplineNumber, tenant.getHelpLineNumber());
        parametersMap.put(TenantColumnNames.code, tenant.getCode());
        return parametersMap;
    }
}