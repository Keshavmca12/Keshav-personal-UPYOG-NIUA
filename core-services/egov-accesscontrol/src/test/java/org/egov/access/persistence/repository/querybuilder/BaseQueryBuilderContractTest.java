package org.egov.access.persistence.repository.querybuilder;

import static org.junit.Assert.assertTrue;

import java.util.Arrays;

import org.egov.access.domain.criteria.ActionSearchCriteria;
import org.junit.Test;

public class BaseQueryBuilderContractTest {

	@Test
	public void testQueryBuildersImplementBaseQueryBuilder() {
		ActionFinderQueryBuilder finder = new ActionFinderQueryBuilder(ActionSearchCriteria.builder().build());
		assertTrue(finder instanceof BaseQueryBuilder);
		assertTrue(finder.build().contains("eg_action"));
		assertTrue(new ValidateActionQueryBuilder(
				org.egov.access.domain.criteria.ValidateActionCriteria.builder().actionUrl("/x").tenantId("t")
						.roleNames(Arrays.asList("R")).build()) instanceof BaseQueryBuilder);
		assertTrue(new RoleFinderQueryBuilder(
				org.egov.access.domain.criteria.RoleSearchCriteria.builder().build()) instanceof BaseQueryBuilder);
	}

}