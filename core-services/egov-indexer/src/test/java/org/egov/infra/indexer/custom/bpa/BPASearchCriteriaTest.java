package org.egov.infra.indexer.custom.bpa;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class BPASearchCriteriaTest {

	@Test
	void isEmpty_allNull_isTrue() {
		assertThat(new BPASearchCriteria().isEmpty()).isTrue();
	}

	@Test
	void isEmpty_anyFieldSet_isFalse() {
		BPASearchCriteria criteria = BPASearchCriteria.builder().tenantId("pg.citya").build();
		assertThat(criteria.isEmpty()).isFalse();
	}

	@Test
	void tenantIdOnly_onlyTenant_isTrue() {
		BPASearchCriteria criteria = BPASearchCriteria.builder().tenantId("pg.citya").build();
		assertThat(criteria.tenantIdOnly()).isTrue();
	}

	@Test
	void tenantIdOnly_withOtherField_isFalse() {
		BPASearchCriteria criteria = BPASearchCriteria.builder()
				.tenantId("pg.citya")
				.status("ACTIVE")
				.build();
		assertThat(criteria.tenantIdOnly()).isFalse();
	}

	@Test
	void tenantIdOnly_paginationFieldsIgnored() {
		BPASearchCriteria criteria = BPASearchCriteria.builder().tenantId("pg").build();
		criteria.setFromDate(1L);
		criteria.setOffset(1);
		assertThat(criteria.tenantIdOnly()).isTrue();
	}

	@ParameterizedTest
	@MethodSource("singleFieldPopulators")
	void isEmpty_eachFieldAlone_isFalse(Consumer<BPASearchCriteria> populator) {
		BPASearchCriteria criteria = new BPASearchCriteria();
		populator.accept(criteria);
		assertThat(criteria.isEmpty()).isFalse();
	}

	static Stream<Consumer<BPASearchCriteria>> singleFieldPopulators() {
		return Stream.of(
				c -> c.setTenantId("pg"),
				c -> c.setStatus("ACTIVE"),
				c -> c.setIds(List.of("id1")),
				c -> c.setEdcrNumber("EDCR"),
				c -> c.setApplicationNo("APP"),
				c -> c.setApprovalNo("APR"),
				c -> c.setMobileNumber("9999999999"),
				c -> c.setLandId(List.of("land")),
				c -> c.setApprovalDate(1L),
				c -> c.setOwnerIds(List.of("o1")),
				c -> c.setBusinessService(List.of("BPA")),
				c -> c.setLocality("loc"),
				c -> c.setApplicationType("NEW"),
				c -> c.setServiceType("SVC"));
	}

	@Test
	void isEmpty_fromDateToDateCreatedBy_paginationIgnored() {
		BPASearchCriteria criteria = new BPASearchCriteria();
		criteria.setFromDate(1L);
		criteria.setToDate(2L);
		criteria.setCreatedBy(List.of("u1"));
		criteria.setOffset(0);
		criteria.setLimit(10);
		assertThat(criteria.isEmpty()).isTrue();
	}

	@Test
	void builderSetsIgnoredFields() {
		BPASearchCriteria criteria = BPASearchCriteria.builder()
				.landId(List.of("l1"))
				.ownerIds(List.of("o1"))
				.businessService(List.of("BPA"))
				.createdBy(List.of("u1"))
				.build();
		assertThat(criteria.getLandId()).containsExactly("l1");
		assertThat(criteria.isEmpty()).isFalse();
	}
}