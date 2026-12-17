package org.egov.infra.indexer.support;

import org.egov.infra.indexer.util.IndexerConstants;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThatCode;

class ResidualCoverageTest {

	@Test
	void indexerConstants_areReadable() {
		org.assertj.core.api.Assertions.assertThat(new IndexerConstants()).isNotNull();
		org.assertj.core.api.Assertions.assertThat(IndexerConstants.ES_INDEX_HEADER_FORMAT).contains("index");
		org.assertj.core.api.Assertions.assertThat(IndexerConstants.SAVE_PGR_TOPIC).isNotBlank();
		org.assertj.core.api.Assertions.assertThat(IndexerConstants.RAINMAKER_PGR_MODULE_NAME).isNotBlank();
	}

	@ParameterizedTest
	@ValueSource(strings = {
			"org.egov.infra.indexer.custom.bpa.landinfo.OwnerInfo",
			"org.egov.infra.indexer.custom.bpa.landinfo.UserInfo",
			"org.egov.infra.indexer.custom.bpa.landinfo.EnrichedUnit",
			"org.egov.infra.indexer.custom.bpa.landinfo.LandInfo",
			"org.egov.infra.indexer.custom.pt.OwnerInfo",
			"org.egov.infra.indexer.custom.pt.Role",
			"org.egov.infra.indexer.custom.pt.PropertyDetail",
			"org.egov.infra.indexer.custom.pt.PropertyRequest",
			"org.egov.infra.indexer.custom.pt.PropertyResponse",
			"org.egov.infra.indexer.custom.pgr.ActionInfo",
			"org.egov.infra.indexer.custom.pgr.ActionHistory",
			"org.egov.infra.indexer.custom.pgr.AuditDetails",
			"org.egov.infra.indexer.custom.bpa.Workflow",
			"org.egov.infra.indexer.custom.bpa.landinfo.LandInfo",
			"org.egov.infra.indexer.custom.bpa.landinfo.UserInfo",
			"org.egov.infra.indexer.custom.bpa.landinfo.TenantRole",
			"org.egov.infra.indexer.custom.bpa.landinfo.OccupancyType",
			"org.egov.infra.indexer.custom.pt.PropertyRequest",
			"org.egov.infra.indexer.custom.pt.PropertyResponse"
	})
	void deeplyExerciseHighMissPojos(String className) {
		assertThatCode(() -> ClasspathModelExerciseTest.exerciseClass(className))
				.as(className)
				.doesNotThrowAnyException();
	}
}