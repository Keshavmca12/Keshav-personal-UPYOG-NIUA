package org.egov.access.persistence.repository.rowmapper;

import org.egov.access.domain.model.Action;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Component;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;

@Component
public class ActionRowMapper implements RowMapper<Action> {

	@Override
	public Action mapRow(final ResultSet rs, final int rowNum) throws SQLException {
		return Action.builder().id(rs.getLong("a_id")).name(rs.getString("a_name"))
				.url(rs.getString("a_url")).displayName(rs.getString("a_displayname"))
				.serviceCode(rs.getString("a_servicecode")).parentModule(rs.getString("a_parentmodule"))
				.enabled(rs.getBoolean("a_enabled")).createdBy(rs.getLong("a_createdby"))
				.createdDate(toInstant(rs.getTimestamp("a_createddate")))
				.lastModifiedBy(rs.getLong("a_lastmodifiedby"))
				.lastModifiedDate(toInstant(rs.getTimestamp("a_lastmodifieddate")))
				.orderNumber(rs.getInt("a_ordernumber"))
				.queryParams(rs.getString("a_queryparams")).tenantId(rs.getString("ra_tenantId")).build();
	}

	private static Instant toInstant(final Timestamp timestamp) {
		return timestamp == null ? null : timestamp.toInstant();
	}
}