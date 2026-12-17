package org.egov.infra.indexer.support;

import org.egov.IndexerApplicationRunnerImpl;
import org.egov.infra.indexer.consumer.config.BPACustomIndexConsumerConfig;
import org.egov.infra.indexer.consumer.config.CoreIndexConsumerConfig;
import org.egov.infra.indexer.consumer.config.LegacyIndexConsumerConfig;
import org.egov.infra.indexer.consumer.config.PGRCustomIndexConsumerConfig;
import org.egov.infra.indexer.consumer.config.PTCustomIndexConsumerConfig;
import org.egov.infra.indexer.consumer.config.ReindexConsumerConfig;
import org.egov.infra.indexer.consumer.config.StoppingErrorHandler;
import org.egov.infra.indexer.web.contract.Mapping.ConfigKeyEnum;
import org.egov.tracer.KafkaConsumerErrorHandler;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.listener.KafkaMessageListenerContainer;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

import static org.mockito.Mockito.doCallRealMethod;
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
		doCallRealMethod().when(core).startContainer();
		doThrow(new RuntimeException("container")).when(core).container();
		assertThatBooleanFalse(core.startContainer());
		KafkaMessageListenerContainer<String, String> started = mock(KafkaMessageListenerContainer.class);
		ReflectionTestUtils.setField(core, "kafkaListenerContainer", started);
		doThrow(new RuntimeException("stop")).when(started).stop();
		assertThatBooleanFalse(core.pauseContainer());

		LegacyIndexConsumerConfig legacy = spy(new LegacyIndexConsumerConfig(kafkaError,
				mock(org.egov.infra.indexer.consumer.LegacyIndexMessageListener.class), runner));
		stubBroker(legacy);
		ReflectionTestUtils.setField(legacy, "legacyIndexTopic", "legacy-index");
		ReflectionTestUtils.setField(legacy, "ptLegacyTopic", "pt-legacy");
		ReflectionTestUtils.setField(legacy, "pgrLegacyTopic", "pgr-legacy");
		doThrow(new RuntimeException("boom")).when(legacy).startContainer();
		legacy.run(null);
		doCallRealMethod().when(legacy).startContainer();
		doThrow(new RuntimeException("container")).when(legacy).container();
		assertThatBooleanFalse(legacy.startContainer());
		ReflectionTestUtils.setField(legacy, "kafkaListenerContainer", started);
		doThrow(new RuntimeException("stop")).when(started).stop();
		assertThatBooleanFalse(legacy.pauseContainer());

		ReindexConsumerConfig reindex = spy(new ReindexConsumerConfig(kafkaError,
				mock(org.egov.infra.indexer.consumer.ReindexMessageListener.class), runner));
		stubBroker(reindex);
		ReflectionTestUtils.setField(reindex, "reindexTopic", "reindex-topic");
		doThrow(new RuntimeException("boom")).when(reindex).startContainer();
		reindex.run(null);
		doCallRealMethod().when(reindex).startContainer();
		doThrow(new RuntimeException("container")).when(reindex).container();
		assertThatBooleanFalse(reindex.startContainer());
		doReturn(container).when(reindex).container();
		reindex.startContainer();
		doThrow(new RuntimeException("stop")).when(container).stop();
		assertThatBooleanFalse(reindex.pauseContainer());

		PTCustomIndexConsumerConfig pt = spy(new PTCustomIndexConsumerConfig(kafkaError,
				mock(org.egov.infra.indexer.consumer.PTCustomIndexMessageListener.class), runner));
		stubBroker(pt);
		ReflectionTestUtils.setField(pt, "ptCreateTopic", "pt-create");
		ReflectionTestUtils.setField(pt, "ptUpdateTopic", "pt-update");
		ReflectionTestUtils.setField(pt, "ptLegacyTopic", "pt-legacy");
		doThrow(new RuntimeException("boom")).when(pt).startContainer();
		pt.run(null);
		doCallRealMethod().when(pt).startContainer();
		doThrow(new RuntimeException("container")).when(pt).container();
		assertThatBooleanFalse(pt.startContainer());
		ReflectionTestUtils.setField(pt, "kafkaListenerContainer", container);
		doThrow(new RuntimeException("stop")).when(container).stop();
		assertThatBooleanFalse(pt.pauseContainer());

		PGRCustomIndexConsumerConfig pgr = spy(new PGRCustomIndexConsumerConfig(kafkaError,
				mock(org.egov.infra.indexer.consumer.PGRCustomIndexMessageListener.class)));
		stubBroker(pgr);
		stubPgrTopics(pgr);
		doThrow(new RuntimeException("boom")).when(pgr).startContainer();
		pgr.run(null);
		doCallRealMethod().when(pgr).startContainer();
		doThrow(new RuntimeException("container")).when(pgr).container();
		assertThatBooleanFalse(pgr.startContainer());
		ReflectionTestUtils.setField(pgr, "kafkaListenerContainer", container);
		doThrow(new RuntimeException("stop")).when(container).stop();
		assertThatBooleanFalse(pgr.pauseContainer());

		BPACustomIndexConsumerConfig bpa = spy(new BPACustomIndexConsumerConfig(
				mock(StoppingErrorHandler.class), kafkaError,
				mock(org.egov.infra.indexer.consumer.BPACustomIndexMessageListener.class), runner));
		stubBroker(bpa);
		ReflectionTestUtils.setField(bpa, "bpaCreateTopic", "bpa-create");
		ReflectionTestUtils.setField(bpa, "bpaUpdateTopic", "bpa-update");
		doThrow(new RuntimeException("boom")).when(bpa).startContainer();
		bpa.run(null);
	}

	private static void assertThatBooleanFalse(boolean value) {
		org.assertj.core.api.Assertions.assertThat(value).isFalse();
	}

	private static void stubPgrTopics(PGRCustomIndexConsumerConfig pgr) {
		ReflectionTestUtils.setField(pgr, "pgrCreateTopic", "pgr-create");
		ReflectionTestUtils.setField(pgr, "pgrUpdateTopic", "pgr-update");
		ReflectionTestUtils.setField(pgr, "pgrLegacyTopic", "pgr-legacy");
		ReflectionTestUtils.setField(pgr, "pgrServicesCreateTopic", "pgr-sc");
		ReflectionTestUtils.setField(pgr, "pgrServicesLegacyTopic", "pgr-sl");
		ReflectionTestUtils.setField(pgr, "pgrServicesBatchCreateTopic", "pgr-sb");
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