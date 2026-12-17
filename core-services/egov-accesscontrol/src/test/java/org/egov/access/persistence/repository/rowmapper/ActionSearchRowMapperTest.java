package org.egov.access.persistence.repository.rowmapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.sql.ResultSet;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;

@RunWith(MockitoJUnitRunner.class)
public class ActionSearchRowMapperTest {

	@Mock
	private ResultSet resultSet;

	@Test
	public void testMapRowGroupsByServiceCode() throws Exception {
		ActionSearchRowMapper mapper = new ActionSearchRowMapper();
		stubRow(resultSet, 1L, "PGR", "/a", "ActionA");
		mapper.mapRow(resultSet, 0);
		stubRow(resultSet, 2L, "PGR", "/b", "ActionB");
		mapper.mapRow(resultSet, 1);
		stubRow(resultSet, 3L, "ESS", "/c", "ActionC");
		mapper.mapRow(resultSet, 2);

		assertThat(mapper.getActionMap()).hasSize(2);
		assertThat(mapper.getActionMap().get("PGR")).hasSize(2);
		assertThat(mapper.getActionMap().get("ESS")).hasSize(1);
		assertThat(mapper.mapRow(resultSet, 3)).isNull();
	}

	private static void stubRow(ResultSet rs, long id, String serviceCode, String url, String name) throws Exception {
		when(rs.getLong("id")).thenReturn(id);
		when(rs.getString("url")).thenReturn(url);
		when(rs.getString("name")).thenReturn(name);
		when(rs.getString("servicecode")).thenReturn(serviceCode);
		when(rs.getString("displayname")).thenReturn(name);
		when(rs.getBoolean("enabled")).thenReturn(true);
		when(rs.getString("parentmodule")).thenReturn("mod");
		when(rs.getString("queryparams")).thenReturn("");
		when(rs.getInt("ordernumber")).thenReturn(1);
	}

}