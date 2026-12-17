package org.egov.infra.indexer.controller;

import org.egov.common.contract.request.RequestInfo;
import org.egov.common.contract.request.User;
import org.egov.infra.indexer.producer.IndexerProducer;
import org.egov.infra.indexer.service.LegacyIndexService;
import org.egov.infra.indexer.service.ReindexService;
import org.egov.infra.indexer.validator.Validator;
import org.egov.infra.indexer.web.contract.LegacyIndexRequest;
import org.egov.infra.indexer.web.contract.LegacyIndexResponse;
import org.egov.infra.indexer.web.contract.ReindexRequest;
import org.egov.infra.indexer.web.contract.ReindexResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class IndexerControllerTest {

	@Mock
	private IndexerProducer indexerProducer;
	@Mock
	private ReindexService reindexService;
	@Mock
	private LegacyIndexService legacyIndexService;
	@Mock
	private Validator validator;

	@InjectMocks
	private IndexerController controller;

	private RequestInfo requestInfo;

	@BeforeEach
	void setUp() {
		requestInfo = RequestInfo.builder()
				.userInfo(User.builder().uuid("user-uuid").roles(List.of()).build())
				.build();
	}

	@Test
	void produceIndexJson_successReturnsOk() {
		Map<String, Object> body = Map.of("id", "1");
		ResponseEntity<?> response = controller.produceIndexJson("payments", body);
		assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
		assertThat(response.getBody()).isEqualTo(body);
		verify(indexerProducer).producer("payments", body);
	}

	@Test
	void produceIndexJson_failureReturnsInternalServerError() {
		Map<String, Object> body = Map.of("id", "1");
		doThrow(new RuntimeException("kafka down")).when(indexerProducer).producer("payments", body);
		ResponseEntity<?> response = controller.produceIndexJson("payments", body);
		assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
		assertThat(response.getBody()).isEqualTo(body);
	}

	@Test
	void reIndexData_validatesAndReturnsJob() {
		ReindexRequest request = new ReindexRequest();
		request.setRequestInfo(requestInfo);
		request.setReindexTopic("topic");
		request.setTenantId("t1");
		ReindexResponse job = ReindexResponse.builder().jobId("job-1").build();
		when(reindexService.createReindexJob(request)).thenReturn(job);

		ResponseEntity<?> response = controller.reIndexData(request);

		verify(validator).validaterReindexRequest(request);
		assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
		assertThat(response.getBody()).isEqualTo(job);
	}

	@Test
	void legacyIndexData_validatesAndReturnsJob() {
		LegacyIndexRequest request = new LegacyIndexRequest();
		request.setRequestInfo(requestInfo);
		request.setLegacyIndexTopic("legacy-topic");
		request.setTenantId("t1");
		LegacyIndexResponse job = LegacyIndexResponse.builder().jobId("job-2").build();
		when(legacyIndexService.createLegacyindexJob(request)).thenReturn(job);

		ResponseEntity<?> response = controller.legacyIndexData(request);

		verify(validator).validaterLegacyindexRequest(request);
		assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
		assertThat(response.getBody()).isEqualTo(job);
	}
}