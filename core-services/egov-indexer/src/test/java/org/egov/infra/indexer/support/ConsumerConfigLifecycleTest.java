package org.egov.infra.indexer.support;

import org.egov.IndexerApplicationRunnerImpl;
import org.egov.infra.indexer.consumer.config.BPACustomIndexConsumerConfig;
import org.egov.infra.indexer.consumer.config.CoreIndexConsumerConfig;
import org.egov.infra.indexer.consumer.config.LegacyIndexConsumerConfig;
import org.egov.infra.indexer.consumer.config.PGRCustomIndexConsumerConfig;
import org.egov.infra.indexer.consumer.config.PTCustomIndexConsumerConfig;
import org.egov.infra.indexer.consumer.config.ReindexConsumerConfig;
import org.egov.infra.indexer.web.contract.Mapping.ConfigKeyEnum;
import org.egov.tracer.KafkaConsumerErrorHandler;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.listener.KafkaMessageListenerContainer;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ConsumerConfigLifecycleTest {

	@Test
	@SuppressWarnings("unchecked")
	void startAndPauseContainers() throws Exception {
		IndexerApplicationRunnerImpl runner = mock(IndexerApplicationRunnerImpl.class);
		when(runner.getTopicMaps()).thenReturn(new ConcurrentHashMap<>(java.util.Map.of(
				ConfigKeyEnum.INDEX.toString(), new ArrayList<>(List.of("core-topic")),
				ConfigKeyEnum.LEGACYINDEX.toString(), new ArrayList<>(List.of("legacy-topic")),
				ConfigKeyEnum.REINDEX.toString(), new ArrayList<>(List.of("reindex-topic")))));
		KafkaConsumerErrorHandler kafkaError = mock(KafkaConsumerErrorHandler.class);

		BPACustomIndexConsumerConfig bpa = spy(new BPACustomIndexConsumerConfig(
				mock(org.egov.infra.indexer.consumer.config.StoppingErrorHandler.class), kafkaError,
				mock(org.egov.infra.indexer.consumer.BPACustomIndexMessageListener.class), runner));
		stubBroker(bpa);
		stubBpaTopics(bpa);
		KafkaMessageListenerContainer<String, String> container = mock(KafkaMessageListenerContainer.class);
		doReturn(container).when(bpa).container();
		assertThat(bpa.startContainer()).isTrue();
		verify(container).start();
		assertThat(bpa.pauseContainer()).isTrue();
		verify(container).stop();

		CoreIndexConsumerConfig core = spy(new CoreIndexConsumerConfig(kafkaError,
				mock(org.egov.infra.indexer.consumer.CoreIndexMessageListener.class), runner));
		stubBroker(core);
		stubCoreTopics(core);
		doReturn(container).when(core).container();
		core.run(null);

		LegacyIndexConsumerConfig legacy = spy(new LegacyIndexConsumerConfig(kafkaError,
				mock(org.egov.infra.indexer.consumer.LegacyIndexMessageListener.class), runner));
		stubBroker(legacy);
		ReflectionTestUtils.setField(legacy, "legacyIndexTopic", "legacy-index");
		ReflectionTestUtils.setField(legacy, "ptLegacyTopic", "pt-legacy");
		ReflectionTestUtils.setField(legacy, "pgrLegacyTopic", "pgr-legacy");
		doReturn(container).when(legacy).container();
		legacy.run(null);

		PTCustomIndexConsumerConfig pt = spy(new PTCustomIndexConsumerConfig(kafkaError,
				mock(org.egov.infra.indexer.consumer.PTCustomIndexMessageListener.class), runner));
		stubBroker(pt);
		ReflectionTestUtils.setField(pt, "ptCreateTopic", "pt-create");
		ReflectionTestUtils.setField(pt, "ptUpdateTopic", "pt-update");
		ReflectionTestUtils.setField(pt, "ptLegacyTopic", "pt-legacy");
		doReturn(container).when(pt).container();
		pt.run(null);

		PGRCustomIndexConsumerConfig pgr = spy(new PGRCustomIndexConsumerConfig(kafkaError,
				mock(org.egov.infra.indexer.consumer.PGRCustomIndexMessageListener.class)));
		stubBroker(pgr);
		stubPgrTopics(pgr);
		doReturn(container).when(pgr).container();
		pgr.run(null);

		ReindexConsumerConfig reindex = spy(new ReindexConsumerConfig(kafkaError,
				mock(org.egov.infra.indexer.consumer.ReindexMessageListener.class), runner));
		stubBroker(reindex);
		ReflectionTestUtils.setField(reindex, "reindexTopic", "reindex-topic");
		doReturn(container).when(reindex).container();
		reindex.run(null);
	}

	@Test
	@SuppressWarnings("unchecked")
	void allConsumerConfigs_startPauseAndSetTopicsWithExclusions() throws Exception {
		IndexerApplicationRunnerImpl runner = mock(IndexerApplicationRunnerImpl.class);
		when(runner.getTopicMaps()).thenReturn(new ConcurrentHashMap<>(java.util.Map.of(
				ConfigKeyEnum.INDEX.toString(), new ArrayList<>(List.of(
						"core-topic", "pgr-create", "pt-create", "bpa-create")),
				ConfigKeyEnum.LEGACYINDEX.toString(), new ArrayList<>(List.of("legacy-topic")),
				ConfigKeyEnum.REINDEX.toString(), new ArrayList<>(List.of("reindex-topic")))));
		KafkaConsumerErrorHandler kafkaError = mock(KafkaConsumerErrorHandler.class);
		KafkaMessageListenerContainer<String, String> container = mock(KafkaMessageListenerContainer.class);

		CoreIndexConsumerConfig core = spy(new CoreIndexConsumerConfig(kafkaError,
				mock(org.egov.infra.indexer.consumer.CoreIndexMessageListener.class), runner));
		stubBroker(core);
		stubCoreTopics(core);
		doReturn(container).when(core).container();
		core.setTopics();
		assertThat(core.startContainer()).isTrue();
		assertThat(core.pauseContainer()).isTrue();

		ReindexConsumerConfig reindex = spy(new ReindexConsumerConfig(kafkaError,
				mock(org.egov.infra.indexer.consumer.ReindexMessageListener.class), runner));
		stubBroker(reindex);
		ReflectionTestUtils.setField(reindex, "reindexTopic", "reindex-topic");
		doReturn(container).when(reindex).container();
		assertThat(reindex.startContainer()).isTrue();
		assertThat(reindex.pauseContainer()).isTrue();

		LegacyIndexConsumerConfig legacy = spy(new LegacyIndexConsumerConfig(kafkaError,
				mock(org.egov.infra.indexer.consumer.LegacyIndexMessageListener.class), runner));
		stubBroker(legacy);
		ReflectionTestUtils.setField(legacy, "legacyIndexTopic", "legacy-index");
		ReflectionTestUtils.setField(legacy, "ptLegacyTopic", "pt-legacy");
		ReflectionTestUtils.setField(legacy, "pgrLegacyTopic", "pgr-legacy");
		doReturn(container).when(legacy).container();
		assertThat(legacy.startContainer()).isTrue();
		assertThat(legacy.pauseContainer()).isTrue();

		PTCustomIndexConsumerConfig pt = spy(new PTCustomIndexConsumerConfig(kafkaError,
				mock(org.egov.infra.indexer.consumer.PTCustomIndexMessageListener.class), runner));
		stubBroker(pt);
		ReflectionTestUtils.setField(pt, "ptCreateTopic", "pt-create");
		ReflectionTestUtils.setField(pt, "ptUpdateTopic", "pt-update");
		ReflectionTestUtils.setField(pt, "ptLegacyTopic", "pt-legacy");
		doReturn(container).when(pt).container();
		assertThat(pt.startContainer()).isTrue();
		assertThat(pt.pauseContainer()).isTrue();

		PGRCustomIndexConsumerConfig pgr = spy(new PGRCustomIndexConsumerConfig(kafkaError,
				mock(org.egov.infra.indexer.consumer.PGRCustomIndexMessageListener.class)));
		stubBroker(pgr);
		stubPgrTopics(pgr);
		doReturn(container).when(pgr).container();
		assertThat(pgr.startContainer()).isTrue();
		assertThat(pgr.pauseContainer()).isTrue();
	}

	@Test
	@SuppressWarnings("unchecked")
	void pauseContainer_handlesStopFailure() {
		@SuppressWarnings("rawtypes")
		KafkaMessageListenerContainer container = mock(KafkaMessageListenerContainer.class);
		BPACustomIndexConsumerConfig bpa = new BPACustomIndexConsumerConfig(
				mock(org.egov.infra.indexer.consumer.config.StoppingErrorHandler.class),
				mock(KafkaConsumerErrorHandler.class),
				mock(org.egov.infra.indexer.consumer.BPACustomIndexMessageListener.class),
				mock(IndexerApplicationRunnerImpl.class));
		org.springframework.test.util.ReflectionTestUtils.setField(bpa, "kafkaListenerContainer", container);
		org.mockito.Mockito.doThrow(new RuntimeException("stop")).when(container).stop();
		assertThat(bpa.pauseContainer()).isFalse();
	}

	@Test
	void coreConsumerConfig_run_swallowsStartFailure() throws Exception {
		IndexerApplicationRunnerImpl runner = mock(IndexerApplicationRunnerImpl.class);
		when(runner.getTopicMaps()).thenReturn(new ConcurrentHashMap<>(java.util.Map.of(
				ConfigKeyEnum.INDEX.toString(), new ArrayList<>(List.of("core-topic")))));
		CoreIndexConsumerConfig core = spy(new CoreIndexConsumerConfig(mock(KafkaConsumerErrorHandler.class),
				mock(org.egov.infra.indexer.consumer.CoreIndexMessageListener.class), runner));
		stubBroker(core);
		stubCoreTopics(core);
		doThrow(new RuntimeException("start")).when(core).startContainer();
		core.run(null);
	}

	@Test
	@SuppressWarnings("unchecked")
	void startContainer_handlesContainerCreationFailure() throws Exception {
		BPACustomIndexConsumerConfig bpa = spy(new BPACustomIndexConsumerConfig(
				mock(org.egov.infra.indexer.consumer.config.StoppingErrorHandler.class),
				mock(KafkaConsumerErrorHandler.class),
				mock(org.egov.infra.indexer.consumer.BPACustomIndexMessageListener.class),
				mock(IndexerApplicationRunnerImpl.class)));
		stubBroker(bpa);
		stubBpaTopics(bpa);
		doThrow(new RuntimeException("boom")).when(bpa).container();
		assertThat(bpa.startContainer()).isFalse();
	}

	private static void stubBroker(Object config) {
		ReflectionTestUtils.setField(config, "brokerAddress", "localhost:9092");
		ReflectionTestUtils.setField(config, "consumerGroup", "grp");
	}

	private static void stubBpaTopics(BPACustomIndexConsumerConfig bpa) {
		ReflectionTestUtils.setField(bpa, "bpaCreateTopic", "bpa-create");
		ReflectionTestUtils.setField(bpa, "bpaUpdateTopic", "bpa-update");
		ReflectionTestUtils.setField(bpa, "bpaUpdateWorkflowTopic", "bpa-workflow");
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
	}

	private static void stubPgrTopics(PGRCustomIndexConsumerConfig pgr) {
		ReflectionTestUtils.setField(pgr, "pgrCreateTopic", "pgr-create");
		ReflectionTestUtils.setField(pgr, "pgrUpdateTopic", "pgr-update");
		ReflectionTestUtils.setField(pgr, "pgrLegacyTopic", "pgr-legacy");
		ReflectionTestUtils.setField(pgr, "pgrServicesCreateTopic", "pgr-sc");
		ReflectionTestUtils.setField(pgr, "pgrServicesLegacyTopic", "pgr-sl");
		ReflectionTestUtils.setField(pgr, "pgrServicesBatchCreateTopic", "pgr-sb");
	}
}