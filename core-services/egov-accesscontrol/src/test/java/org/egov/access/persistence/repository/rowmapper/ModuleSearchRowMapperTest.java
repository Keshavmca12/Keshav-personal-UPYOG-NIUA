package org.egov.access.persistence.repository.rowmapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.sql.ResultSet;

import org.egov.access.web.contract.action.Module;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;

@RunWith(MockitoJUnitRunner.class)
public class ModuleSearchRowMapperTest {

	@Mock
	private ResultSet resultSet;

	@Test
	public void mapRowPopulatesModule() throws Exception {
		when(resultSet.getLong("id")).thenReturn(10L);
		when(resultSet.getString("code")).thenReturn("PGR");
		when(resultSet.getString("name")).thenReturn("PGR");
		when(resultSet.getString("displayname")).thenReturn("Grievance");
		when(resultSet.getString("parentmodule")).thenReturn("1");
		when(resultSet.getBoolean("enabled")).thenReturn(true);

		Module module = new ModuleSearchRowMapper().mapRow(resultSet, 0);

		assertThat(module.getId()).isEqualTo(10L);
		assertThat(module.getCode()).isEqualTo("PGR");
		assertThat(module.isEnabled()).isTrue();
		assertThat(module.getParentModule()).isEqualTo("1");
	}
}