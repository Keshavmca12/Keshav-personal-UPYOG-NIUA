package org.egov.infra.indexer.support;

import org.egov.infra.indexer.util.IndexerConstants;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ResidualCoverageTest {

	@Test
	void indexerConstants_areReadable() {
		assertThat(new IndexerConstants()).isNotNull();
		assertThat(IndexerConstants.ES_INDEX_HEADER_FORMAT).contains("index");
		assertThat(IndexerConstants.SAVE_PGR_TOPIC).isNotBlank();
		assertThat(IndexerConstants.RAINMAKER_PGR_MODULE_NAME).isNotBlank();
	}
}