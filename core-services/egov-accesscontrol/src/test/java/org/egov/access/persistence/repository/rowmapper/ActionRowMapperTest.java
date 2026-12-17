package org.egov.access.persistence.repository.rowmapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.sql.Date;
import java.sql.ResultSet;

import org.egov.access.domain.model.Action;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;

@RunWith(MockitoJUnitRunner.Silent.class)
public class ActionRowMapperTest {

	@Mock
	private ResultSet resultSet;

	@Test
	public void testMapRow() throws Exception {
		when(resultSet.getLong("a_id")).thenReturn(10L);
		when(resultSet.getString("a_name")).thenReturn("name");
		when(resultSet.getString("a_url")).thenReturn("/url");
		when(resultSet.getString("a_displayname")).thenReturn("display");
		when(resultSet.getString("a_servicecode")).thenReturn("SVC");
		when(resultSet.getString("a_parentmodule")).thenReturn("parent");
		when(resultSet.getBoolean("a_enabled")).thenReturn(true);
		when(resultSet.getLong("a_createdby")).thenReturn(1L);
		when(resultSet.getDate("a_createddate")).thenReturn(Date.valueOf("2020-01-01"));
		when(resultSet.getLong("a_lastmodifiedby")).thenReturn(2L);
		when(resultSet.getDate("a_lastmodifieddate")).thenReturn(Date.valueOf("2020-01-02"));
		when(resultSet.getInt("a_ordernumber")).thenReturn(3);
		when(resultSet.getString("a_queryparams")).thenReturn("p=1");
		when(resultSet.getString("ra_tenantId")).thenReturn("default");

		Action action = new ActionRowMapper().mapRow(resultSet, 0);

		assertThat(action.getId()).isEqualTo(10L);
		assertThat(action.getName()).isEqualTo("name");
		assertThat(action.getUrl()).isEqualTo("/url");
		assertThat(action.getTenantId()).isEqualTo("default");
		assertThat(action.isEnabled()).isTrue();
	}

}