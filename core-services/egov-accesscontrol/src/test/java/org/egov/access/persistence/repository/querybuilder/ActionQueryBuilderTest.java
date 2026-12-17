package org.egov.access.persistence.repository.querybuilder;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.Test;

public class ActionQueryBuilderTest {

	@Test
	public void buildsStaticQueries() {
		assertThat(ActionQueryBuilder.insertActionQuery()).contains("INSERT INTO eg_action");
		assertThat(ActionQueryBuilder.updateActionQuery()).containsIgnoringCase("update eg_action");
		assertThat(ActionQueryBuilder.checkActionNameExit()).contains("eg_action");
		assertThat(ActionQueryBuilder.checkCombinationOfUrlAndqueryparamsExist()).contains("queryparams");
	}
}