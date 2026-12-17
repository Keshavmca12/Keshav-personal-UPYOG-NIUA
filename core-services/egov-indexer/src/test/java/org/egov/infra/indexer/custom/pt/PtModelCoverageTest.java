package org.egov.infra.indexer.custom.pt;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class PtModelCoverageTest {

	@Test
	void ownerInfo_andUser_populateEqualsAndToString() {
		OwnerInfo owner = new OwnerInfo();
		owner.setIsPrimaryOwner(true);
		owner.setOwnerShipPercentage(50d);
		owner.setOwnerType("OWNER");
		owner.setInstitutionId("inst");
		owner.setRelationship(OwnerInfo.RelationshipEnum.FATHER);
		owner.setName("Owner");
		owner.setTenantId("pg.citya");

		OwnerInfo other = new OwnerInfo();
		other.setIsPrimaryOwner(true);
		other.setOwnerShipPercentage(50d);
		other.setOwnerType("OWNER");
		other.setInstitutionId("inst");
		other.setRelationship(OwnerInfo.RelationshipEnum.FATHER);
		other.setName("Owner");
		other.setTenantId("pg.citya");

		assertThat(owner).isEqualTo(other);
		assertThat(owner.toString()).contains("Owner");
		other.setName("Different");
		assertThat(owner).isNotEqualTo(other);

		assertThat(OwnerInfo.RelationshipEnum.fromValue("FATHER")).isEqualTo(OwnerInfo.RelationshipEnum.FATHER);
		assertThat(OwnerInfo.RelationshipEnum.fromValue("missing")).isNull();
	}

	@Test
	void role_andPropertyDetailEnums_exerciseFromValue() {
		Role role = new Role();
		role.setCode("TL_ADMIN");
		role.setName("Admin");
		assertThat(role.getCode()).isEqualTo("TL_ADMIN");

		assertThat(PropertyDetail.ChannelEnum.fromValue("SYSTEM")).isNotNull();
		assertThat(PropertyDetail.SourceEnum.fromValue("MUNICIPAL_RECORDS")).isNotNull();
		assertThat(Property.CreationReasonEnum.fromValue("NEWPROPERTY")).isNotNull();
	}

	@Test
	void propertyRequestResponse_roundTrip() {
		Property property = Property.builder().propertyId("PT-1").build();
		PropertyRequest request = PropertyRequest.builder()
				.properties(List.of(property))
				.build();
		PropertyResponse response = PropertyResponse.builder()
				.properties(List.of(property))
				.build();
		assertThat(request.getProperties().get(0).getPropertyId()).isEqualTo("PT-1");
		assertThat(response.getProperties().get(0).getPropertyId()).isEqualTo("PT-1");
	}
}