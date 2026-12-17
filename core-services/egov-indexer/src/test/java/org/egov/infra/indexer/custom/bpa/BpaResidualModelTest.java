package org.egov.infra.indexer.custom.bpa;

import org.egov.infra.indexer.custom.bpa.landinfo.Boundary;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class BpaResidualModelTest {

	@Test
	void landinfoBoundary_noArgsConstructor() {
		Boundary boundary = new Boundary();
		boundary.setCode("W-1");
		assertThat(boundary.getCode()).isEqualTo("W-1");
	}

	@Test
	void enrichedBpa_builder() {
		EnrichedBPA enriched = EnrichedBPA.builder().applicationNo("APP-1").build();
		assertThat(enriched.getApplicationNo()).isEqualTo("APP-1");
	}

	@Test
	void bpa_fluentSetters() {
		BPA bpa = new BPA();
		bpa.applicationNo("APP-2").tenantId("pg.citya");
		assertThat(bpa.getApplicationNo()).isEqualTo("APP-2");
	}
}