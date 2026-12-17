package org.egov.infra.indexer.consumer;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.egov.infra.indexer.custom.pgr.PGRCustomDecorator;
import org.egov.infra.indexer.custom.pt.PTCustomDecorator;
import org.egov.infra.indexer.service.DataTransformationService;
import org.egov.infra.indexer.service.IndexerService;
import org.egov.infra.indexer.util.IndexerConstants;
import org.egov.infra.indexer.util.IndexerUtils;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CustomMessageListenerCoverageTest {

	@Mock
	private IndexerService indexerService;
	@Mock
	private IndexerUtils indexerUtils;
	@Mock
	private DataTransformationService transformationService;
	@Mock
	private PGRCustomDecorator pgrCustomDecorator;
	@Mock
	private PTCustomDecorator ptCustomDecorator;

	@Test
	void pgrListener_saveTopic_enrichesAndIndexes() throws Exception {
		PGRCustomIndexMessageListener listener = new PGRCustomIndexMessageListener(indexerService, transformationService,
				indexerUtils, pgrCustomDecorator);
		when(pgrCustomDecorator.enrichDepartmentPlaceholderInPgrRequest(anyString())).thenReturn("{\"department\":\"x\"}");
		when(pgrCustomDecorator.getDepartmentCodeForPgrRequest(anyString())).thenReturn("DEPT");

		listener.onMessage(new ConsumerRecord<>(IndexerConstants.SAVE_PGR_TOPIC, 0, 0L, "k", "{}"));
		verify(indexerService).esIndexer(IndexerConstants.SAVE_PGR_TOPIC, "{\"department\":\"x\"}");

		doThrow(new RuntimeException("fail")).when(indexerService).esIndexer(anyString(), anyString());
		listener.onMessage(new ConsumerRecord<>(IndexerConstants.SAVE_PGR_REQUEST_BATCH_TOPIC, 0, 0L, "k", "{}"));
	}

	@Test
	void pgrListener_invalidServiceResponse_isSwallowed() {
		PGRCustomIndexMessageListener listener = new PGRCustomIndexMessageListener(indexerService, transformationService,
				indexerUtils, pgrCustomDecorator);
		when(indexerUtils.getObjectMapper()).thenReturn(new ObjectMapper());
		listener.onMessage(new ConsumerRecord<>("pgr-create", 0, 0L, "k", "{not-json"));
	}

	@Test
	void pgrListener_serviceResponseTopic_transformsAndIndexes() throws Exception {
		PGRCustomIndexMessageListener listener = new PGRCustomIndexMessageListener(indexerService, transformationService,
				indexerUtils, pgrCustomDecorator);
		when(indexerUtils.getObjectMapper()).thenReturn(new ObjectMapper());
		when(pgrCustomDecorator.dataTransformationForPGR(any())).thenReturn(new org.egov.infra.indexer.custom.pgr.PGRIndexObject());

		String payload = "{\"services\":[],\"actionHistory\":[]}";
		listener.onMessage(new ConsumerRecord<>("pgr-create", 0, 0L, "k", payload));
		verify(indexerService).esIndexer(eq("pgr-create"), anyString());
	}

	@Test
	void ptListener_createTopic_skipsPtUpdateTransform() throws Exception {
		PTCustomIndexMessageListener listener = new PTCustomIndexMessageListener(indexerService, indexerUtils,
				ptCustomDecorator);
		ReflectionTestUtils.setField(listener, "ptUpdateTopic", "pt-update");
		when(indexerUtils.getObjectMapper()).thenReturn(new ObjectMapper());
		when(ptCustomDecorator.transformData(any())).thenAnswer(inv -> inv.getArgument(0));

		String payload = "{\"RequestInfo\":{},\"Properties\":[{\"propertyId\":\"PT-1\",\"propertyDetails\":[]}]}";
		listener.onMessage(new ConsumerRecord<>("pt-create", 0, 0L, "k", payload));
		verify(ptCustomDecorator, org.mockito.Mockito.never()).dataTransformForPTUpdate(any());
	}

	@Test
	void ptListener_updateTopic_transformsRequest() throws Exception {
		PTCustomIndexMessageListener listener = new PTCustomIndexMessageListener(indexerService, indexerUtils,
				ptCustomDecorator);
		ReflectionTestUtils.setField(listener, "ptUpdateTopic", "pt-update");
		when(indexerUtils.getObjectMapper()).thenReturn(new ObjectMapper());
		when(ptCustomDecorator.dataTransformForPTUpdate(any())).thenAnswer(inv -> inv.getArgument(0));
		when(ptCustomDecorator.transformData(any())).thenAnswer(inv -> inv.getArgument(0));

		String payload = "{\"RequestInfo\":{},\"Properties\":[{\"propertyId\":\"PT-1\",\"propertyDetails\":[]}]}";
		listener.onMessage(new ConsumerRecord<>("pt-update", 0, 0L, "k", payload));
		verify(ptCustomDecorator).dataTransformForPTUpdate(any());
		verify(indexerService).esIndexer(eq("pt-update"), anyString());
	}

	@Test
	void ptListener_invalidPayload_isSwallowed() {
		PTCustomIndexMessageListener listener = new PTCustomIndexMessageListener(indexerService, indexerUtils,
				ptCustomDecorator);
		when(indexerUtils.getObjectMapper()).thenReturn(new ObjectMapper());
		listener.onMessage(new ConsumerRecord<>("pt-create", 0, 0L, "k", "not-json"));
	}
}