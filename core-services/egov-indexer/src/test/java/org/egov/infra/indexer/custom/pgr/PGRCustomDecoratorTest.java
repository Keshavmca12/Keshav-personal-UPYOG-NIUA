package org.egov.infra.indexer.custom.pgr;

import org.egov.common.contract.request.RequestInfo;
import org.egov.infra.indexer.util.IndexerConstants;
import org.egov.infra.indexer.util.IndexerUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PGRCustomDecoratorTest {

	@Mock
	private IndexerUtils indexerUtils;
	@Mock
	private RestTemplate restTemplate;

	private PGRCustomDecorator decorator;

	@BeforeEach
	void setUp() {
		decorator = new PGRCustomDecorator(indexerUtils, restTemplate);
		ReflectionTestUtils.setField(decorator, "mdmsHost", "http://mdms/");
		ReflectionTestUtils.setField(decorator, "mdmsEndpoint", "/mdms-v2/v1/_search");
		ReflectionTestUtils.setField(decorator, "stateLevelTenantId", "pg");
		when(indexerUtils.getObjectMapper()).thenReturn(new com.fasterxml.jackson.databind.ObjectMapper());
		when(indexerUtils.splitCamelCase(anyString())).thenAnswer(inv -> inv.getArgument(0, String.class));
	}

	@Test
	void dataTransformationForPGR_departmentRoutingOfficer_setsGroWithoutAssignee() {
		Service service = Service.builder().serviceCode("NoisePollution").build();
		ActionInfo routing = ActionInfo.builder().by("Department Grievance Routing Officer: DRO-1").build();
		ServiceResponse response = ServiceResponse.builder()
				.services(List.of(service))
				.actionHistory(List.of(ActionHistory.builder().actions(List.of(routing)).build()))
				.build();

		PGRIndexObject indexObject = decorator.dataTransformationForPGR(response);

		assertThat(indexObject.getServiceRequests().get(0).getGro())
				.isEqualTo("Department Grievance Routing Officer");
		assertThat(indexObject.getServiceRequests().get(0).getAssignee()).isNull();
	}

	@Test
	void dataTransformationForPGR_enrichesGroAndAssignee() {
		Service service = Service.builder().serviceCode("NoisePollution").build();
		ActionInfo groAction = ActionInfo.builder()
				.by("Grievance Routing Officer: GRO-1")
				.assignee("emp-uuid")
				.build();
		ActionInfo employeeAction = ActionInfo.builder().by("Employee: EMP-1").build();
		ActionHistory history = ActionHistory.builder()
				.actions(List.of(employeeAction, groAction))
				.build();
		ServiceResponse response = ServiceResponse.builder()
				.services(List.of(service))
				.actionHistory(List.of(history))
				.build();

		PGRIndexObject indexObject = decorator.dataTransformationForPGR(response);

		assertThat(indexObject.getServiceRequests()).hasSize(1);
		assertThat(indexObject.getServiceRequests().get(0).getGro()).isEqualTo("Grievance Routing Officer");
		assertThat(indexObject.getServiceRequests().get(0).getAssignee()).isEqualTo("emp-uuid");
	}

	@Test
	void dataTransformationForPGR_employeeAssigneeWhenNoGro() {
		Service service = Service.builder().serviceCode("WaterSupply").build();
		ActionInfo employeeAction = ActionInfo.builder().by("Employee: EMP-2").build();
		ServiceResponse response = ServiceResponse.builder()
				.services(List.of(service))
				.actionHistory(List.of(ActionHistory.builder().actions(List.of(employeeAction)).build()))
				.build();

		PGRIndexObject indexObject = decorator.dataTransformationForPGR(response);

		assertThat(indexObject.getServiceRequests().get(0).getAssignee()).isEqualTo("Employee");
	}

	@Test
	void getDepartment_returnsMdmsValue() {
		when(restTemplate.postForObject(anyString(), any(), any()))
				.thenReturn(Map.of("MdmsRes", Map.of("RAINMAKER-PGR", Map.of("ServiceDefs", List.of("ENG")))));

		assertThat(decorator.getDepartment(Service.builder().serviceCode("NoisePollution").build())).isEqualTo("ENG");
	}

	@Test
	void getDepartment_emptyList_returnsNull() {
		when(restTemplate.postForObject(anyString(), any(), any()))
				.thenReturn(Map.of("MdmsRes", Map.of("RAINMAKER-PGR", Map.of("ServiceDefs", List.of()))));

		assertThat(decorator.getDepartment(Service.builder().serviceCode("NoisePollution").build())).isNull();
	}

	@Test
	void getDepartment_exception_returnsNull() {
		when(restTemplate.postForObject(anyString(), any(), any())).thenThrow(new RuntimeException("mdms"));

		assertThat(decorator.getDepartment(Service.builder().serviceCode("NoisePollution").build())).isNull();
	}

	@Test
	void enrichDepartmentPlaceholderInPgrRequest_appendsPlaceholders() {
		String enriched = decorator.enrichDepartmentPlaceholderInPgrRequest("{\"service\":{\"serviceCode\":\"X\"}");

		assertThat(enriched).contains(IndexerConstants.DEPARTMENT_PLACEHOLDER);
		assertThat(enriched).contains(IndexerConstants.DEPT_CODE_PLACEHOLDER);
	}

	@Test
	void getDepartmentCodeForPgrRequest_readsServiceCodeFromKafkaJson() {
		when(restTemplate.postForObject(anyString(), any(), any()))
				.thenReturn(Map.of("MdmsRes", Map.of("RAINMAKER-PGR", Map.of("ServiceDefs", List.of("SAN")))));

		String dept = decorator.getDepartmentCodeForPgrRequest("{\"service\":{\"serviceCode\":\"Garbage\"}}");

		assertThat(dept).isEqualTo("SAN");
	}

	@Test
	void dataTransformationForPGR_skipsBlankActionBy() {
		Service service = Service.builder().serviceCode("X").build();
		ActionInfo blank = ActionInfo.builder().by(" ").build();
		ServiceResponse response = ServiceResponse.builder()
				.services(List.of(service))
				.actionHistory(List.of(ActionHistory.builder().actions(List.of(blank)).build()))
				.build();

		assertThat(decorator.dataTransformationForPGR(response).getServiceRequests()).hasSize(1);
	}

	@Test
	void getDepartmentCodeForPgrRequest_emptyServiceDefs_returnsNull() {
		when(restTemplate.postForObject(anyString(), any(), any()))
				.thenReturn(Map.of("MdmsRes", Map.of("RAINMAKER-PGR", Map.of("ServiceDefs", List.of()))));

		assertThat(decorator.getDepartmentCodeForPgrRequest("{\"service\":{\"serviceCode\":\"X\"}}")).isNull();
	}

	@Test
	void getDepartmentCodeForPgrRequest_onFailure_returnsNull() {
		when(restTemplate.postForObject(anyString(), any(), any())).thenThrow(new RuntimeException("down"));
		assertThat(decorator.getDepartmentCodeForPgrRequest("{\"service\":{\"serviceCode\":\"X\"}}")).isNull();
	}

	@Test
	void prepareMdMsRequestForDept_buildsCriteria() {
		StringBuilder uri = new StringBuilder();
		var req = decorator.prepareMdMsRequestForDept(uri, "pg", "NoisePollution", new RequestInfo());

		assertThat(uri.toString()).contains("mdms");
		assertThat(req.getMdmsCriteria().getTenantId()).isEqualTo("pg");
	}
}