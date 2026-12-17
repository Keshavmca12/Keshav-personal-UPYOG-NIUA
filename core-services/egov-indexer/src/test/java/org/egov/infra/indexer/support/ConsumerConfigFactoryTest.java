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
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class ConsumerConfigFactoryTest {

	@Test
	void eachConfig_exposesKafkaFactories() throws Exception {
		IndexerApplicationRunnerImpl runner = mock(IndexerApplicationRunnerImpl.class);
		org.mockito.Mockito.when(runner.getTopicMaps()).thenReturn(new ConcurrentHashMap<>(java.util.Map.of(
				ConfigKeyEnum.INDEX.toString(), new ArrayList<>(List.of("core-topic")),
				ConfigKeyEnum.LEGACYINDEX.toString(), new ArrayList<>(List.of("legacy-topic")),
				ConfigKeyEnum.REINDEX.toString(), new ArrayList<>(List.of("reindex-topic")))));
		KafkaConsumerErrorHandler kafkaError = mock(KafkaConsumerErrorHandler.class);

		CoreIndexConsumerConfig core = new CoreIndexConsumerConfig(kafkaError,
				mock(org.egov.infra.indexer.consumer.CoreIndexMessageListener.class), runner);
		stubBroker(core);
		stubCoreTopics(core);
		assertThat(core.consumerFactory()).isNotNull();
		assertThat(core.kafkaListenerContainerFactory()).isNotNull();
		assertThat(core.container()).isNotNull();

		LegacyIndexConsumerConfig legacy = new LegacyIndexConsumerConfig(kafkaError,
				mock(org.egov.infra.indexer.consumer.LegacyIndexMessageListener.class), runner);
		stubBroker(legacy);
		ReflectionTestUtils.setField(legacy, "legacyIndexTopic", "legacy-index");
		ReflectionTestUtils.setField(legacy, "ptLegacyTopic", "pt-legacy");
		ReflectionTestUtils.setField(legacy, "pgrLegacyTopic", "pgr-legacy");
		legacy.setTopics();
		assertThat(legacy.consumerFactory()).isNotNull();
		assertThat(legacy.kafkaListenerContainerFactory()).isNotNull();
		assertThat(legacy.container()).isNotNull();

		ReindexConsumerConfig reindex = new ReindexConsumerConfig(kafkaError,
				mock(org.egov.infra.indexer.consumer.ReindexMessageListener.class), runner);
		stubBroker(reindex);
		ReflectionTestUtils.setField(reindex, "reindexTopic", "reindex-topic");
		reindex.setTopics();
		assertThat(reindex.consumerFactory()).isNotNull();
		assertThat(reindex.kafkaListenerContainerFactory()).isNotNull();

		PTCustomIndexConsumerConfig pt = new PTCustomIndexConsumerConfig(kafkaError,
				mock(org.egov.infra.indexer.consumer.PTCustomIndexMessageListener.class), runner);
		stubBroker(pt);
		ReflectionTestUtils.setField(pt, "ptCreateTopic", "pt-create");
		ReflectionTestUtils.setField(pt, "ptUpdateTopic", "pt-update");
		ReflectionTestUtils.setField(pt, "ptLegacyTopic", "pt-legacy");
		pt.setTopics();
		assertThat(pt.consumerFactory()).isNotNull();
		assertThat(pt.kafkaListenerContainerFactory()).isNotNull();

		PGRCustomIndexConsumerConfig pgr = new PGRCustomIndexConsumerConfig(kafkaError,
				mock(org.egov.infra.indexer.consumer.PGRCustomIndexMessageListener.class));
		stubBroker(pgr);
		stubPgrTopics(pgr);
		pgr.setTopics();
		assertThat(pgr.consumerFactory()).isNotNull();
		assertThat(pgr.kafkaListenerContainerFactory()).isNotNull();

		BPACustomIndexConsumerConfig bpa = new BPACustomIndexConsumerConfig(
				mock(StoppingErrorHandler.class), kafkaError,
				mock(org.egov.infra.indexer.consumer.BPACustomIndexMessageListener.class), runner);
		stubBroker(bpa);
		ReflectionTestUtils.setField(bpa, "bpaCreateTopic", "bpa-create");
		ReflectionTestUtils.setField(bpa, "bpaUpdateTopic", "bpa-update");
		ReflectionTestUtils.setField(bpa, "bpaUpdateWorkflowTopic", "bpa-workflow");
		assertThat(bpa.consumerFactory()).isNotNull();
		assertThat(bpa.kafkaListenerContainerFactory()).isNotNull();
		bpa.setTopics();
		assertThat(bpa.startContainer()).isTrue();
		assertThat(bpa.pauseContainer()).isTrue();
		bpa.run(null);

		core.run(null);
		assertThat(core.startContainer()).isTrue();
		assertThat(core.pauseContainer()).isTrue();

		assertThat(legacy.startContainer()).isTrue();
		assertThat(legacy.pauseContainer()).isTrue();
		legacy.run(null);

		assertThat(reindex.startContainer()).isTrue();
		assertThat(reindex.pauseContainer()).isTrue();
		reindex.run(null);

		assertThat(pt.startContainer()).isTrue();
		assertThat(pt.pauseContainer()).isTrue();
		pt.run(null);

		assertThat(pgr.startContainer()).isTrue();
		assertThat(pgr.pauseContainer()).isTrue();
		pgr.run(null);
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

	private static void stubPgrTopics(PGRCustomIndexConsumerConfig pgr) {
		ReflectionTestUtils.setField(pgr, "pgrCreateTopic", "pgr-create");
		ReflectionTestUtils.setField(pgr, "pgrUpdateTopic", "pgr-update");
		ReflectionTestUtils.setField(pgr, "pgrLegacyTopic", "pgr-legacy");
		ReflectionTestUtils.setField(pgr, "pgrServicesCreateTopic", "pgr-sc");
		ReflectionTestUtils.setField(pgr, "pgrServicesLegacyTopic", "pgr-sl");
		ReflectionTestUtils.setField(pgr, "pgrServicesBatchCreateTopic", "pgr-sb");
	}
}