package org.egov.access.persistence.repository.rowmapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.sql.ResultSet;

import org.egov.access.domain.model.Role;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;

@RunWith(MockitoJUnitRunner.class)
public class RoleRowMapperTest {

	@Mock
	private ResultSet resultSet;

	@Test
	public void testMapRow() throws Exception {
		when(resultSet.getString("r_name")).thenReturn("Citizen");
		when(resultSet.getString("r_description")).thenReturn("desc");
		when(resultSet.getString("r_code")).thenReturn("CITIZEN");

		Role role = new RoleRowMapper().mapRow(resultSet, 0);

		assertThat(role.getName()).isEqualTo("Citizen");
		assertThat(role.getCode()).isEqualTo("CITIZEN");
		assertThat(role.getDescription()).isEqualTo("desc");
	}

}