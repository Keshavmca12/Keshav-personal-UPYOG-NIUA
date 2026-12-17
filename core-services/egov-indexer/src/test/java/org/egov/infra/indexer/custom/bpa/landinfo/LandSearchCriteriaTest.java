package org.egov.infra.indexer.custom.bpa.landinfo;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class LandSearchCriteriaTest {

	@Test
	void isEmpty_allNull_isTrue() {
		assertThat(new LandSearchCriteria().isEmpty()).isTrue();
	}

	@ParameterizedTest
	@MethodSource("singleFieldPopulators")
	void isEmpty_eachFieldAlone_isFalse(Consumer<LandSearchCriteria> populator) {
		LandSearchCriteria criteria = new LandSearchCriteria();
		populator.accept(criteria);
		assertThat(criteria.isEmpty()).isFalse();
	}

	@Test
	void tenantIdOnly_withOnlyTenant_isTrue() {
		assertThat(LandSearchCriteria.builder().tenantId("pg").build().tenantIdOnly()).isTrue();
	}

	@Test
	void tenantIdOnly_withExtraField_isFalse() {
		assertThat(LandSearchCriteria.builder().tenantId("pg").locality("l").build().tenantIdOnly()).isFalse();
	}

	static Stream<Consumer<LandSearchCriteria>> singleFieldPopulators() {
		return Stream.of(
				c -> c.setTenantId("pg"),
				c -> c.setIds(List.of("id")),
				c -> c.setLandUId("uid"),
				c -> c.setMobileNumber("9"),
				c -> c.setLocality("loc"));
	}
}