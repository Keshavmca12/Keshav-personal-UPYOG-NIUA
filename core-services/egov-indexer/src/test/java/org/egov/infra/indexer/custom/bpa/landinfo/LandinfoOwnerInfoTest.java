package org.egov.infra.indexer.custom.bpa.landinfo;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class LandinfoOwnerInfoTest {

	@Test
	void toCommonUser_mapsCoreFields() {
		OwnerInfo owner = fullOwner();
		var user = owner.toCommonUser();
		assertThat(user.getUuid()).isEqualTo("uuid-1");
		assertThat(user.getName()).isEqualTo("Owner");
		assertThat(user.getTenantId()).isEqualTo("pg.citya");
	}

	@Test
	void noArgsConstructor_settersAndCopyConstructor_coverFields() {
		OwnerInfo blank = new OwnerInfo();
		blank.setTenantId("pg.citya");
		blank.setName("Owner");
		blank.setOwnerId("oid");
		blank.setMobileNumber("5123456789");
		blank.setGender("M");
		blank.setFatherOrHusbandName("Father");
		blank.setCorrespondenceAddress("addr");
		blank.setIsPrimaryOwner(true);
		blank.setOwnerShipPercentage(java.math.BigDecimal.TEN);
		blank.setOwnerType("OWNER");
		blank.setInstitutionId("inst");
		blank.setDocuments(java.util.List.of());
		blank.setRelationship(Relationship.FATHER);
		blank.setAdditionalDetails(Map.of("k", "v"));
		assertThat(blank.isIsPrimaryOwner()).isTrue();

		OwnerInfo copy = new OwnerInfo(fullOwner());
		assertThat(copy.getName()).isEqualTo("Owner");
		copy.setUserName("user");
		copy.setUuid("uuid-1");
	}

	@Test
	void equalsHashCodeAndToString_coverModel() {
		OwnerInfo owner = fullOwner();
		OwnerInfo same = fullOwner();
		assertThat(owner).isEqualTo(same);
		assertThat(owner.hashCode()).isEqualTo(same.hashCode());
		assertThat(owner.toString()).contains("Owner");
		same.setName("Other");
		assertThat(owner).isNotEqualTo(same);
	}

	private static OwnerInfo fullOwner() {
		return OwnerInfo.builder()
				.id(1L)
				.uuid("uuid-1")
				.name("Owner")
				.tenantId("pg.citya")
				.ownerId("oid")
				.mobileNumber("5123456789")
				.gender("M")
				.fatherOrHusbandName("Father")
				.correspondenceAddress("addr")
				.isPrimaryOwner(true)
				.ownerType("OWNER")
				.institutionId("inst")
				.relationship(Relationship.FATHER)
				.build();
	}
}