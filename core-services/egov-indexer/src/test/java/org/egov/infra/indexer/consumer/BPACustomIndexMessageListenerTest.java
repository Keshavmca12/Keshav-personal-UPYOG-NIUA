package org.egov.infra.indexer.consumer;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.egov.infra.indexer.custom.bpa.BPACustomDecorator;
import org.egov.infra.indexer.custom.bpa.BPARequest;
import org.egov.infra.indexer.custom.bpa.EnrichedBPARequest;
import org.egov.infra.indexer.producer.IndexerProducer;
import org.egov.infra.indexer.service.IndexerService;
import org.egov.infra.indexer.util.IndexerUtils;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BPACustomIndexMessageListenerTest {

	@Mock
	private IndexerService indexerService;
	@Mock
	private IndexerUtils indexerUtils;
	@Mock
	private BPACustomDecorator bpaCustomDecorator;
	@Mock
	private IndexerProducer indexerProducer;

	@InjectMocks
	private BPACustomIndexMessageListener listener;

	@Test
	void onMessage_transformsAndIndexes() throws Exception {
		ObjectMapper mapper = new ObjectMapper();
		when(indexerUtils.getObjectMapperWithNull()).thenReturn(mapper);
		when(bpaCustomDecorator.transformData(any(BPARequest.class)))
				.thenReturn(EnrichedBPARequest.builder().build());

		listener.onMessage(new ConsumerRecord<>("bpa-create", 0, 0L, "k",
				"{\"RequestInfo\":{},\"BPA\":{\"tenantId\":\"t\"}}"));

		verify(indexerService).esIndexer(eq("bpa-create"), any());
	}

	@Test
	void onMessage_invalidPayload_isSwallowed() {
		when(indexerUtils.getObjectMapperWithNull()).thenReturn(new ObjectMapper());
		listener.onMessage(new ConsumerRecord<>("bpa-create", 0, 0L, "k", "not-json"));
	}
}