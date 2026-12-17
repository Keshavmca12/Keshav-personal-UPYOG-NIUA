package org.egov.tenant.persistence.rowmapper;


import org.egov.tenant.domain.model.TenantType;
import org.egov.tenant.persistence.entity.Tenant;
import org.egov.tenant.persistence.entity.TenantColumnNames;
import org.springframework.jdbc.core.RowMapper;

import java.sql.ResultSet;
import java.sql.SQLException;

public class TenantRowMapper implements RowMapper<Tenant> {

    @Override
    public Tenant mapRow(final ResultSet rs, final int rowNum) throws SQLException {

        return Tenant.builder()
            .id(rs.getLong(TenantColumnNames.id))
            .code(rs.getString(TenantColumnNames.code))
            .name(rs.getString(TenantColumnNames.name))
            .description(rs.getString(TenantColumnNames.description))
            .domainUrl(rs.getString(TenantColumnNames.domainUrl))
            .logoId(rs.getString(TenantColumnNames.logoId))
            .imageId(rs.getString(TenantColumnNames.imageId))
            .type(TenantType.valueOf(rs.getString(TenantColumnNames.type)))
            .twitterUrl(rs.getString(TenantColumnNames.twitterUrl))
            .facebookUrl(rs.getString(TenantColumnNames.facebookUrl))
            .emailId(rs.getString(TenantColumnNames.emailId))
            .address(rs.getString(TenantColumnNames.address))
            .contactNumber(rs.getString(TenantColumnNames.contactNumber))
            .helplineNumber(rs.getString(TenantColumnNames.helplineNumber))
            .build();
    }
}