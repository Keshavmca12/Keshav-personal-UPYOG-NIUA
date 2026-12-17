package org.egov.infra.indexer.custom.pt;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class PtModelCoverageTest {

	@Test
	void user_equals_exercisesAllComparedFields() {
		User a = new User();
		a.setUuid("u1");
		a.setName("Name");
		a.setMobileNumber("5123456789");
		User b = new User();
		b.setUuid("u1");
		b.setName("Name");
		b.setMobileNumber("5123456789");
		assertThat(a).isEqualTo(b);
		b.setUuid("u2");
		assertThat(a).isNotEqualTo(b);
		b.setUuid("u1");
		b.setName("Other");
		assertThat(a).isNotEqualTo(b);
		b.setName("Name");
		b.setMobileNumber("6123456789");
		assertThat(a).isNotEqualTo(b);
		assertThat(a.hashCode()).isNotEqualTo(b.hashCode());
	}

	@Test
	void role_copyConstructor_fromCommonContract() {
		org.egov.common.contract.request.Role common = org.egov.common.contract.request.Role.builder()
				.id(7L)
				.code("CITIZEN")
				.name("Citizen")
				.build();
		Role role = new Role(common);
		assertThat(role.getId()).isEqualTo(7L);
		assertThat(role.getCode()).isEqualTo("CITIZEN");
	}

	@Test
	void user_addRoles_andPopulatedFields() {
		User user = new User();
		user.setId(1L);
		user.setUserName("user");
		user.setPassword("pwd");
		user.setSalutation("Mr");
		user.setGender("M");
		user.setEmailId("e@x.com");
		user.setAltContactNumber("99");
		user.setPan("PAN");
		user.setAadhaarNumber("123456789012");
		user.setPermanentAddress("pa");
		user.setPermanentCity("pc");
		user.setPermanentPincode("111111");
		user.setCorrespondenceCity("cc");
		user.setCorrespondencePincode("222222");
		user.setCorrespondenceAddress("ca");
		user.setActive(true);
		user.setDob(1L);
		user.setLocale("en_IN");
		user.setType("EMPLOYEE");
		user.setTenantId("pg");
		user.addRolesItem(new Role());
		assertThat(user.getRoles()).hasSize(1);
		assertThat(user.toString()).contains("user");
	}

	@Test
	void ownerInfo_andUser_populateEqualsAndToString() {
		OwnerInfo owner = new OwnerInfo();
		owner.setIsPrimaryOwner(true);
		owner.setOwnerShipPercentage(50d);
		owner.setOwnerType("OWNER");
		owner.setInstitutionId("inst");
		owner.setRelationship(OwnerInfo.RelationshipEnum.FATHER);
		owner.setName("Owner");
		owner.setMobileNumber("5123456789");
		owner.setTenantId("pg.citya");

		OwnerInfo other = new OwnerInfo();
		other.setIsPrimaryOwner(true);
		other.setOwnerShipPercentage(50d);
		other.setOwnerType("OWNER");
		other.setInstitutionId("inst");
		other.setRelationship(OwnerInfo.RelationshipEnum.FATHER);
		other.setName("Owner");
		other.setMobileNumber("5123456789");
		other.setTenantId("pg.citya");

		assertThat(owner).isEqualTo(other);
		assertThat(owner.toString()).contains("Owner");
		other.setName("Different");
		assertThat(owner).isNotEqualTo(other);
		other.setName("Owner");
		other.setMobileNumber("6123456789");
		assertThat(owner).isNotEqualTo(other);

		assertThat(OwnerInfo.RelationshipEnum.fromValue("FATHER")).isEqualTo(OwnerInfo.RelationshipEnum.FATHER);
		assertThat(OwnerInfo.RelationshipEnum.fromValue("missing")).isNull();
	}

	@Test
	void ownerInfo_builderConstructor_populatesOwnerFields() {
		OwnerInfo owner = OwnerInfo.builder()
				.name("Owner")
				.tenantId("pg.citya")
				.isPrimaryOwner(true)
				.ownerShipPercentage(100d)
				.ownerType("OWNER")
				.institutionId("inst")
				.relationship(OwnerInfo.RelationshipEnum.FATHER)
				.build();
		assertThat(owner.getOwnerType()).isEqualTo("OWNER");
		assertThat(owner.getIsPrimaryOwner()).isTrue();
	}

	@Test
	void ownerInfo_constructorsAndCitizenDetail() {
		User citizen = new User();
		citizen.setUuid("u");
		citizen.setName("N");
		citizen.setTenantId("pg");
		citizen.setUserName("user");
		citizen.setCreatedBy("c");
		citizen.setCreatedDate(1L);
		citizen.setLastModifiedBy("m");
		citizen.setLastModifiedDate(2L);
		OwnerInfo owner = new OwnerInfo();
		owner.addUserDetail(citizen);
		assertThat(owner.getName()).isEqualTo("N");

		org.egov.common.contract.request.User contractUser = org.egov.common.contract.request.User.builder()
				.uuid("cu")
				.name("CN")
				.tenantId("pg")
				.roles(List.of(org.egov.common.contract.request.Role.builder().code("C").name("Citizen").build()))
				.build();
		OwnerInfo fromContract = new OwnerInfo(contractUser);
		assertThat(fromContract.getRoles()).hasSize(1);

		owner.addCitizenDetail(citizen);
		assertThat(owner.getUuid()).isEqualTo("u");
	}

	@Test
	void role_andPropertyDetailEnums_exerciseFromValue() {
		Role role = new Role();
		role.setCode("TL_ADMIN");
		role.setName("Admin");
		assertThat(role.getCode()).isEqualTo("TL_ADMIN");

		for (PropertyDetail.ChannelEnum channel : PropertyDetail.ChannelEnum.values()) {
			assertThat(PropertyDetail.ChannelEnum.fromValue(channel.toString())).isEqualTo(channel);
		}
		assertThat(PropertyDetail.ChannelEnum.fromValue("UNKNOWN")).isNull();
		for (PropertyDetail.SourceEnum source : PropertyDetail.SourceEnum.values()) {
			assertThat(PropertyDetail.SourceEnum.fromValue(source.toString())).isEqualTo(source);
		}
		assertThat(PropertyDetail.SourceEnum.fromValue("UNKNOWN")).isNull();
		for (Property.CreationReasonEnum reason : Property.CreationReasonEnum.values()) {
			assertThat(Property.CreationReasonEnum.fromValue(reason.toString())).isEqualTo(reason);
		}
	}

	@Test
	void propertyRequestResponse_roundTrip() {
		Property property = Property.builder().propertyId("PT-1").build();
		PropertyRequest request = new PropertyRequest();
		request.addPropertiesItem(property);
		PropertyResponse response = new PropertyResponse();
		response.addPropertiesItem(property);
		assertThat(request.getProperties()).hasSize(1);
		assertThat(response.getProperties()).hasSize(1);

		PropertyResponse builtResponse = PropertyResponse.builder()
				.properties(List.of(property))
				.build();
		assertThat(request.getProperties().get(0).getPropertyId()).isEqualTo("PT-1");
		assertThat(builtResponse.getProperties().get(0).getPropertyId()).isEqualTo("PT-1");
	}
}