package org.egov.infra.indexer.support;

import org.egov.IndexerApplicationRunnerImpl;
import org.egov.infra.indexer.consumer.config.CoreIndexConsumerConfig;
import org.egov.infra.indexer.consumer.config.ReindexConsumerConfig;
import org.egov.infra.indexer.web.contract.Mapping.ConfigKeyEnum;
import org.egov.tracer.KafkaConsumerErrorHandler;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.listener.KafkaMessageListenerContainer;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.when;

class ConsumerConfigStartupFailureTest {

	@Test
	@SuppressWarnings("unchecked")
	void runMethods_swallowStartContainerFailures() throws Exception {
		IndexerApplicationRunnerImpl runner = mock(IndexerApplicationRunnerImpl.class);
		when(runner.getTopicMaps()).thenReturn(new ConcurrentHashMap<>(java.util.Map.of(
				ConfigKeyEnum.INDEX.toString(), new ArrayList<>(List.of("core-topic")),
				ConfigKeyEnum.LEGACYINDEX.toString(), new ArrayList<>(List.of("legacy-topic")),
				ConfigKeyEnum.REINDEX.toString(), new ArrayList<>(List.of("reindex-topic")))));
		KafkaConsumerErrorHandler kafkaError = mock(KafkaConsumerErrorHandler.class);
		KafkaMessageListenerContainer<String, String> container = mock(KafkaMessageListenerContainer.class);

		CoreIndexConsumerConfig core = spy(new CoreIndexConsumerConfig(kafkaError,
				mock(org.egov.infra.indexer.consumer.CoreIndexMessageListener.class), runner));
		stubBroker(core);
		stubCoreTopics(core);
		doThrow(new RuntimeException("boom")).when(core).startContainer();
		core.run(null);

		ReindexConsumerConfig reindex = spy(new ReindexConsumerConfig(kafkaError,
				mock(org.egov.infra.indexer.consumer.ReindexMessageListener.class), runner));
		stubBroker(reindex);
		ReflectionTestUtils.setField(reindex, "reindexTopic", "reindex-topic");
		doReturn(container).when(reindex).container();
		reindex.startContainer();
		doThrow(new RuntimeException("stop")).when(container).stop();
		reindex.pauseContainer();
	}

	private static void stubBroker(Object config) {
		ReflectionTestUtils.setField(config, "brokerAddress", "localhost:9092");
		ReflectionTestUtils.setField(config, "consumerGroup", "grp");
	}

	private static void stubCoreTopics(CoreIndexConsumerConfig core) {
		ReflectionTestUtils.setField(core, "pgrCreateTopic", "pgr-create");
		ReflectionTestUtils.setField(core, "pgrUpdateTopic", "pgr-update");
		ReflectionTestUtils.setField(core, "ptCreateTopic", "pt-create");
		ReflectionTestUtils.setField(core, "ptUpdateTopic", "pt-update");
		ReflectionTestUtils.setField(core, "pgrServicesCreateTopic", "pgr-sc");
		ReflectionTestUtils.setField(core, "pgrServicesBatchCreateTopic", "pgr-sb");
		ReflectionTestUtils.setField(core, "bpaCreateTopic", "bpa-create");
		ReflectionTestUtils.setField(core, "bpaUpdateTopic", "bpa-update");
		ReflectionTestUtils.setField(core, "bpaUpdateWorkflowTopic", "bpa-workflow");
		core.setTopics();
	}
}