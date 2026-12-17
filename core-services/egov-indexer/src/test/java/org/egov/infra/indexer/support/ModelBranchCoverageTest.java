package org.egov.infra.indexer.support;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThatCode;

class ModelBranchCoverageTest {

	@ParameterizedTest
	@ValueSource(strings = {
			"org.egov.infra.indexer.custom.pt.PropertyDetail",
			"org.egov.infra.indexer.custom.pt.OwnerInfo",
			"org.egov.infra.indexer.custom.bpa.landinfo.LandInfo",
			"org.egov.infra.indexer.custom.bpa.landinfo.UserInfo",
			"org.egov.infra.indexer.custom.bpa.landinfo.TenantRole"
	})
	void exerciseHighBranchTypes(String className) {
		assertThatCode(() -> ClasspathModelExerciseTest.exerciseClass(className))
				.doesNotThrowAnyException();
	}
}