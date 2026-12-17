package org.egov.infra.indexer.custom.pt;

import org.egov.common.contract.request.RequestInfo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PTCustomDecoratorTest {

	@Mock
	private RestTemplate restTemplate;

	private PTCustomDecorator decorator;

	@BeforeEach
	void setUp() {
		decorator = new PTCustomDecorator(restTemplate);
		ReflectionTestUtils.setField(decorator, "ptHost", "http://pt/");
		ReflectionTestUtils.setField(decorator, "ptSearchEndPoint", "/property/_search");
	}

	@Test
	void transformData_addsConsumerCodes() {
		PropertyDetail detail = PropertyDetail.builder().assessmentNumber("ASMT-1").build();
		Property property = Property.builder()
				.propertyId("PT-100")
				.propertyDetails(new ArrayList<>(List.of(detail)))
				.build();

		List<Property> result = decorator.transformData(List.of(property));

		assertThat(result.get(0).getConsumerCodes()).containsExactly("PT-100:ASMT-1");
	}

	@Test
	void dataTransformForPTUpdate_mergesHistoricAssessments() {
		PropertyDetail current = PropertyDetail.builder().assessmentNumber("ASMT-NEW").build();
		PropertyDetail historic = PropertyDetail.builder().assessmentNumber("ASMT-OLD").build();
		Property property = Property.builder()
				.propertyId("PT-1")
				.tenantId("pg.citya")
				.propertyDetails(new ArrayList<>(List.of(current)))
				.auditDetails(AuditDetails.builder().build())
				.build();
		PropertyRequest request = PropertyRequest.builder()
				.requestInfo(RequestInfo.builder().build())
				.properties(new ArrayList<>(List.of(property)))
				.build();
		PropertyResponse searchResponse = PropertyResponse.builder()
				.properties(List.of(Property.builder()
						.propertyDetails(List.of(historic))
						.auditDetails(AuditDetails.builder().createdTime(1L).createdBy("creator").build())
						.build()))
				.build();
		when(restTemplate.postForObject(anyString(), any(), any())).thenReturn(searchResponse);

		PropertyRequest updated = decorator.dataTransformForPTUpdate(request);

		assertThat(updated.getProperties().get(0).getPropertyDetails()).hasSize(2);
		assertThat(updated.getProperties().get(0).getAuditDetails().getCreatedBy()).isEqualTo("creator");
	}

	@Test
	void dataTransformForPTUpdate_emptySearchResult_returnsNull() {
		Property property = Property.builder()
				.propertyId("PT-1")
				.tenantId("pg.citya")
				.propertyDetails(new ArrayList<>())
				.auditDetails(AuditDetails.builder().build())
				.build();
		PropertyRequest request = PropertyRequest.builder()
				.requestInfo(RequestInfo.builder().build())
				.properties(List.of(property))
				.build();
		when(restTemplate.postForObject(anyString(), any(), any()))
				.thenReturn(PropertyResponse.builder().properties(List.of()).build());

		assertThat(decorator.dataTransformForPTUpdate(request)).isNull();
	}

	@Test
	void dataTransformForPTUpdate_nullResponse_returnsNull() {
		Property property = Property.builder()
				.propertyId("PT-1")
				.tenantId("pg.citya")
				.propertyDetails(new ArrayList<>())
				.auditDetails(AuditDetails.builder().build())
				.build();
		PropertyRequest request = PropertyRequest.builder()
				.requestInfo(RequestInfo.builder().build())
				.properties(List.of(property))
				.build();
		when(restTemplate.postForObject(anyString(), any(), any())).thenReturn(null);

		assertThat(decorator.dataTransformForPTUpdate(request)).isNull();
	}

	@Test
	void dataTransformForPTUpdate_exception_returnsNull() {
		Property property = Property.builder()
				.propertyId("PT-1")
				.tenantId("pg.citya")
				.propertyDetails(new ArrayList<>())
				.auditDetails(AuditDetails.builder().build())
				.build();
		PropertyRequest request = PropertyRequest.builder()
				.requestInfo(RequestInfo.builder().build())
				.properties(List.of(property))
				.build();
		when(restTemplate.postForObject(anyString(), any(), any())).thenThrow(new RuntimeException("down"));

		assertThat(decorator.dataTransformForPTUpdate(request)).isNull();
	}
}