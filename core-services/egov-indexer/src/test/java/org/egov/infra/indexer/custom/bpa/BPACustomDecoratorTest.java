package org.egov.infra.indexer.custom.bpa;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.egov.common.contract.request.RequestInfo;
import org.egov.infra.indexer.custom.bpa.landinfo.LandInfo;
import org.egov.infra.indexer.custom.bpa.landinfo.Unit;
import org.egov.tracer.model.ServiceCallException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BPACustomDecoratorTest {

	@Mock
	private RestTemplate restTemplate;

	private ObjectMapper mapper;
	private BPACustomDecorator decorator;
	private RequestInfo requestInfo;

	@BeforeEach
	void setUp() {
		mapper = new ObjectMapper();
		decorator = new BPACustomDecorator(restTemplate, mapper);
		ReflectionTestUtils.setField(decorator, "mdmsHost", "http://mdms/");
		ReflectionTestUtils.setField(decorator, "mdmsEndpoint", "/mdms-v2/v1/_search");
		ReflectionTestUtils.setField(decorator, "edcrHost", "http://edcr/");
		ReflectionTestUtils.setField(decorator, "edcrAuthEndPoint", "/auth");
		ReflectionTestUtils.setField(decorator, "getPlanEndPoint", "/plan");
		ReflectionTestUtils.setField(decorator, "bpaHost", "http://bpa/");
		ReflectionTestUtils.setField(decorator, "bpaEndpoint", "/bpa/v1/_search");
		requestInfo = RequestInfo.builder().build();
	}

	@Test
	void transformData_enrichesLandInfoAndUnits() {
		stubRemoteCalls();
		BPARequest request = baseRequest("PENDING");

		EnrichedBPARequest result = decorator.transformData(request);

		assertThat(result.getBPA().getLandInfo().getUnit()).hasSize(1);
		assertThat(result.getBPA().getLandInfo().getPlotArea()).isEqualTo(120);
	}

	@Test
	void transformData_approvedStatusFetchesEdcrPlotArea() {
		stubRemoteCalls();
		BPARequest request = baseRequest("APPROVED");

		EnrichedBPARequest result = decorator.transformData(request);

		assertThat(result.getBPA().getLandInfo().getPlotAreaApproved()).isEqualTo(55.5);
	}

	@Test
	void transformData_blankUsageCategory_usesEmptySet() {
		Unit unit = Unit.builder()
				.id("u1")
				.tenantId("pg.citya")
				.occupancyType("OCC1")
				.usageCategory("   ")
				.build();
		BPA bpa = baseBpa("PENDING");
		bpa.getLandInfo().setUnit(List.of(unit));
		when(restTemplate.postForObject(anyString(), any(), any())).thenAnswer(invocation -> {
			String uri = invocation.getArgument(0, String.class);
			if (uri.contains("/plan")) {
				return edcrPlotPayload();
			}
			if (uri.contains("mdms")) {
				return mdmsNamePayload();
			}
			ArrayList<Object> bpaList = new ArrayList<>();
			bpaList.add(mapper.convertValue(bpa, LinkedHashMap.class));
			LinkedHashMap<String, Object> payload = new LinkedHashMap<>();
			payload.put("BPA", bpaList);
			return payload;
		});

		EnrichedBPARequest result = decorator.transformData(BPARequest.builder().requestInfo(requestInfo).BPA(bpa).build());

		assertThat(result.getBPA().getLandInfo().getUnit().get(0).getUsageCategory()).isEmpty();
	}

	@Test
	void fetchPermitNumber_returnsEdcrFromBpaResponse() {
		LinkedHashMap<String, Object> permitResponse = new LinkedHashMap<>();
		permitResponse.put("BPA", List.of(linkedMap("edcrNumber", "EDCR-PERMIT")));
		when(restTemplate.postForObject(anyString(), any(), any()))
				.thenReturn(bpaSearchPayload())
				.thenReturn(permitResponse);

		String permit = decorator.fetchPermitNumber(requestInfo, baseBpa("PENDING"));

		assertThat(permit).isEqualTo("EDCR-PERMIT");
	}

	@Test
	void fetchPermitNumber_emptyResponse_returnsEmptyString() {
		when(restTemplate.postForObject(anyString(), any(), any())).thenReturn(bpaSearchPayload(), Map.of());

		assertThat(decorator.fetchPermitNumber(requestInfo, baseBpa("PENDING"))).isEmpty();
	}

	@Test
	void fetchPermitNumber_serviceFailure_returnsEmptyString() {
		when(restTemplate.postForObject(anyString(), any(), any()))
				.thenReturn(bpaSearchPayload())
				.thenThrow(new RuntimeException("down"));

		assertThat(decorator.fetchPermitNumber(requestInfo, baseBpa("PENDING"))).isEmpty();
	}

	@Test
	void getPlotAreafromEdcr_nullWhenResponseEmpty() {
		when(restTemplate.postForObject(anyString(), any(), any())).thenReturn(new LinkedHashMap<>());

		assertThat(decorator.getPlotAreafromEdcr("EDCR-1", requestInfo, baseBpa("PENDING"))).isNull();
	}

	@Test
	void getPlotAreafromEdcr_readsPlotArea() {
		when(restTemplate.postForObject(anyString(), any(), any())).thenReturn(edcrPlotPayload());

		assertThat(decorator.getPlotAreafromEdcr("EDCR-1", requestInfo, baseBpa("PENDING"))).isEqualTo(120);
	}

	@Test
	void getEDCRDetails_readsBuiltUpArea() {
		when(restTemplate.postForObject(anyString(), any(), any())).thenReturn(edcrPlotPayload());

		assertThat(decorator.getEDCRDetails("EDCR-1", requestInfo, baseBpa("PENDING"))).isEqualTo(55.5);
	}

	@Test
	void fetchOccupancyNames_emptyTenant_returnsOriginalSet() {
		Set<String> codes = Set.of("OCC");

		assertThat(decorator.fetchOccupancyNames(requestInfo, "", codes)).containsExactlyElementsOf(codes);
	}

	@Test
	void fetchOccupancyCode_blankTenantId_returnsEmptySet() {
		assertThat(decorator.fetchOccupancyCode(requestInfo, "", new String[] { "SUB1" })).isEmpty();
	}

	@Test
	void fetchOccupancyCode_resolvesOccupancyType() {
		when(restTemplate.postForObject(anyString(), any(), any())).thenReturn(mdmsOccupancyPayload());

		Set<String> result = decorator.fetchOccupancyCode(requestInfo, "pg.citya", new String[] { "SUB1" });

		assertThat(result).contains("RES");
	}

	@Test
	void fetchOccupancyNames_mdmsException_returnsInputSet() {
		when(restTemplate.postForObject(anyString(), any(), any())).thenThrow(new RuntimeException("mdms"));

		assertThat(decorator.fetchOccupancyNames(requestInfo, "pg.citya", Set.of("OCC1"))).isEmpty();
	}

	@Test
	void fetchResult_httpClientError_wrapsServiceCallException() {
		when(restTemplate.postForObject(anyString(), any(), any()))
				.thenThrow(HttpClientErrorException.create(HttpStatus.BAD_REQUEST, "bad",
						null, "err".getBytes(StandardCharsets.UTF_8), StandardCharsets.UTF_8));

		assertThatThrownBy(() -> decorator.fetchResult(new StringBuilder("http://svc/"), Map.of()))
				.isInstanceOf(ServiceCallException.class);
	}

	@Test
	void fetchResult_genericException_wrapsServiceCallException() {
		when(restTemplate.postForObject(anyString(), any(), any())).thenThrow(new RuntimeException("io"));

		assertThatThrownBy(() -> decorator.fetchResult(new StringBuilder("http://svc/"), Map.of()))
				.isInstanceOf(ServiceCallException.class);
	}

	@Test
	void getPlotAreafromEdcr_emptyResponse_returnsNull() {
		when(restTemplate.postForObject(anyString(), any(), any())).thenReturn(new LinkedHashMap<>());
		assertThat(decorator.getPlotAreafromEdcr("EDCR-1", requestInfo, baseBpa("APPROVED"))).isNull();
	}

	@Test
	void getPlotAreafromEdcr_fetchFailure_returnsNull() {
		when(restTemplate.postForObject(anyString(), any(), any())).thenThrow(new RuntimeException("edcr"));
		assertThat(decorator.getPlotAreafromEdcr("EDCR-1", requestInfo, baseBpa("APPROVED"))).isNull();
	}

	@Test
	void getEDCRDetails_emptyResponse_returnsNull() {
		when(restTemplate.postForObject(anyString(), any(), any())).thenReturn(new LinkedHashMap<>());
		assertThat(decorator.getEDCRDetails("EDCR-1", requestInfo, baseBpa("APPROVED"))).isNull();
	}

	@Test
	void getEDCRDetails_fetchFailure_returnsNull() {
		when(restTemplate.postForObject(anyString(), any(), any())).thenThrow(new RuntimeException("edcr"));
		assertThat(decorator.getEDCRDetails("EDCR-1", requestInfo, baseBpa("APPROVED"))).isNull();
	}

	@Test
	void fetchOccupancyCode_mdmsFailure_returnsEmpty() {
		when(restTemplate.postForObject(anyString(), any(), any())).thenThrow(new RuntimeException("mdms"));
		assertThat(decorator.fetchOccupancyCode(requestInfo, "pg.citya", new String[] { "SUB1" })).isEmpty();
	}

	@Test
	void bpaSearch_emptyResponse_returnsNull() {
		when(restTemplate.postForObject(anyString(), any(), any())).thenReturn(new LinkedHashMap<>());

		assertThat(decorator.bpaSearch(requestInfo, baseBpa("PENDING"))).isNull();
	}

	@Test
	void bpaSearch_fetchFailure_returnsNull() {
		when(restTemplate.postForObject(anyString(), any(), any())).thenThrow(new RuntimeException("bpa"));
		assertThat(decorator.bpaSearch(requestInfo, baseBpa("PENDING"))).isNull();
	}

	private void stubRemoteCalls() {
		when(restTemplate.postForObject(anyString(), any(), any())).thenAnswer(invocation -> {
			String uri = invocation.getArgument(0, String.class);
			if (uri.contains("/plan")) {
				return edcrPlotPayload();
			}
			if (uri.contains("mdms")) {
				return mdmsNamePayload();
			}
			return bpaSearchPayload();
		});
	}

	private BPARequest baseRequest(String status) {
		return BPARequest.builder()
				.requestInfo(requestInfo)
				.BPA(baseBpa(status))
				.build();
	}

	private BPA baseBpa(String status) {
		Unit unit = Unit.builder()
				.id("u1")
				.tenantId("pg.citya")
				.floorNo("1")
				.unitType("FLAT")
				.occupancyType("OCC1,OCC2")
				.usageCategory("UC1")
				.build();
		LandInfo landInfo = LandInfo.builder()
				.id("land-1")
				.tenantId("pg.citya")
				.unit(List.of(unit))
				.build();
		return BPA.builder()
				.tenantId("pg.citya")
				.applicationNo("APP-1")
				.edcrNumber("EDCR-1")
				.approvalNo("APR-1")
				.status(status)
				.landInfo(landInfo)
				.build();
	}

	private Map<String, Object> bpaSearchPayload() {
		ArrayList<Object> bpaList = new ArrayList<>();
		bpaList.add(mapper.convertValue(baseBpa("PENDING"), LinkedHashMap.class));
		Map<String, Object> payload = new LinkedHashMap<>();
		payload.put("BPA", bpaList);
		return payload;
	}

	private LinkedHashMap<String, Object> edcrPlotPayload() {
		LinkedHashMap<String, Object> planInfo = linkedMap("plotArea", 120);
		LinkedHashMap<String, Object> virtualBuilding = linkedMap("totalBuitUpArea", 55.5);
		LinkedHashMap<String, Object> planDetail = new LinkedHashMap<>();
		planDetail.put("planInformation", planInfo);
		planDetail.put("virtualBuilding", virtualBuilding);
		LinkedHashMap<String, Object> edcrDetail = linkedMap("planDetail", planDetail);
		return linkedMap("edcrDetail", List.of(edcrDetail));
	}

	private LinkedHashMap<String, Object> mdmsNamePayload() {
		LinkedHashMap<String, Object> response = new LinkedHashMap<>();
		response.put("MdmsRes", linkedMap("BPA", linkedMap("OccupancyType", List.of(
				linkedMap("code", "OCC1", "name", "Residential"),
				linkedMap("code", "OCC2", "name", "Commercial")))));
		return response;
	}

	private LinkedHashMap<String, Object> mdmsOccupancyPayload() {
		LinkedHashMap<String, Object> response = new LinkedHashMap<>();
		response.put("MdmsRes", linkedMap("BPA", linkedMap("SubOccupancyType",
				List.of(linkedMap("code", "SUB1", "occupancyType", "RES")))));
		return response;
	}

	@SafeVarargs
	private static LinkedHashMap<String, Object> linkedMap(Object... keysAndValues) {
		LinkedHashMap<String, Object> map = new LinkedHashMap<>();
		for (int i = 0; i < keysAndValues.length; i += 2) {
			map.put((String) keysAndValues[i], keysAndValues[i + 1]);
		}
		return map;
	}
}