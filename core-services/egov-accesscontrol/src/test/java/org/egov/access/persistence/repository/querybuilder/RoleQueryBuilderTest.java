package org.egov.access.persistence.repository.querybuilder;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class RoleQueryBuilderTest {

	@Test
	public void testRoleQueryBuilderStaticQueries() {
		assertEquals(
				"INSERT INTO eg_ms_role(name,code,description,createdby,createddate,lastmodifiedby,lastmodifieddate) values "
						+ "(:name,:code,:description,:createdby,:createddate,:lastmodifiedby,:lastmodifieddate)",
				RoleQueryBuilder.insertRoleQuery());
		assertEquals(
				"update eg_ms_role set code=:code,description=:description,lastmodifiedby=:lastmodifiedby,lastmodifieddate=:lastmodifieddate where name=:name",
				RoleQueryBuilder.updateRoleQuery());
		assertEquals("select code from eg_ms_role where name=:name",
				RoleQueryBuilder.checkRoleNameDuplicationValidationErrors());
	}

}