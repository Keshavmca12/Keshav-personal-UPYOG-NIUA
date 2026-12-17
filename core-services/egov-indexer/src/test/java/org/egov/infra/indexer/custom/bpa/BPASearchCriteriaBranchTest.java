package org.egov.infra.indexer.custom.bpa;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class BPASearchCriteriaBranchTest {

	@Test
	void isEmpty_and_tenantIdOnly_coverAllPredicateBranches() {
		BPASearchCriteria empty = new BPASearchCriteria();
		assertThat(empty.isEmpty()).isTrue();
		assertThat(empty.tenantIdOnly()).isFalse();

		BPASearchCriteria tenantOnly = BPASearchCriteria.builder().tenantId("pg").build();
		assertThat(tenantOnly.isEmpty()).isFalse();
		assertThat(tenantOnly.tenantIdOnly()).isTrue();

		BPASearchCriteria multi = BPASearchCriteria.builder()
				.tenantId("pg")
				.status("ACTIVE")
				.ids(List.of("1"))
				.applicationNo("A")
				.mobileNumber("9")
				.landId(List.of("l"))
				.edcrNumber("E")
				.approvalNo("APR")
				.approvalDate(1L)
				.ownerIds(List.of("o"))
				.businessService(List.of("BPA"))
				.locality("loc")
				.applicationType("NEW")
				.serviceType("SVC")
				.build();
		assertThat(multi.isEmpty()).isFalse();
		assertThat(multi.tenantIdOnly()).isFalse();

		BPASearchCriteria onlyStatus = BPASearchCriteria.builder().status("ACTIVE").build();
		assertThat(onlyStatus.isEmpty()).isFalse();
		assertThat(onlyStatus.tenantIdOnly()).isFalse();
	}
}