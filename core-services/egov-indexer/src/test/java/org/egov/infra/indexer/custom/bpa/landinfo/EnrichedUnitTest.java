package org.egov.infra.indexer.custom.bpa.landinfo;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class EnrichedUnitTest {

	@Test
	void occupancyType_enum_getValue() {
		assertThat(OccupancyType.OWNER.getValue()).isEqualTo("OWNER");
		assertThat(OccupancyType.fromValue("TENANT")).isEqualTo(OccupancyType.TENANT);
	}

	@Test
	void equals_hashCode_andToString() {
		EnrichedUnit a = new EnrichedUnit();
		a.setId("u1");
		a.setTenantId("pg");
		EnrichedUnit b = new EnrichedUnit();
		b.setId("u1");
		b.setTenantId("pg");
		assertThat(a).isEqualTo(b);
		assertThat(a.hashCode()).isEqualTo(b.hashCode());
		b.setId("u2");
		assertThat(a).isNotEqualTo(b);
		assertThat(a.toString()).contains("u1");
	}

	@Test
	void fluentSetters_coverUsageAndOccupancy() {
		EnrichedUnit unit = new EnrichedUnit();
		unit.usageCategory(Set.of("RES")).occupancyType(Set.of("A"));
		assertThat(unit.getUsageCategory()).containsExactly("RES");
		assertThat(unit.getOccupancyType()).containsExactly("A");
	}
}