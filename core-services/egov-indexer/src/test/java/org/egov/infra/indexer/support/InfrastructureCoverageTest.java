package org.egov.infra.indexer.support;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.egov.IndexerApplicationRunnerImpl;
import org.egov.common.contract.request.RequestInfo;
import org.egov.common.contract.request.User;
import org.egov.infra.indexer.bulkindexer.BulkIndexer;
import org.egov.infra.indexer.config.KafkaStreamsConfig;
import org.egov.infra.indexer.consumer.BPACustomIndexMessageListener;
import org.egov.infra.indexer.consumer.CoreIndexMessageListener;
import org.egov.infra.indexer.consumer.LegacyIndexMessageListener;
import org.egov.infra.indexer.consumer.PGRCustomIndexMessageListener;
import org.egov.infra.indexer.consumer.PTCustomIndexMessageListener;
import org.egov.infra.indexer.consumer.ReindexMessageListener;
import org.egov.infra.indexer.consumer.config.BPACustomIndexConsumerConfig;
import org.egov.infra.indexer.consumer.config.CoreIndexConsumerConfig;
import org.egov.infra.indexer.consumer.config.LegacyIndexConsumerConfig;
import org.egov.infra.indexer.consumer.config.PGRCustomIndexConsumerConfig;
import org.egov.infra.indexer.consumer.config.PTCustomIndexConsumerConfig;
import org.egov.infra.indexer.consumer.config.ReindexConsumerConfig;
import org.egov.infra.indexer.consumer.config.StoppingErrorHandler;
import org.egov.infra.indexer.controller.IndexerController;
import org.egov.infra.indexer.custom.bpa.BPACustomDecorator;
import org.egov.infra.indexer.custom.pgr.PGRCustomDecorator;
import org.egov.infra.indexer.custom.pt.PTCustomDecorator;
import org.egov.infra.indexer.producer.IndexerProducer;
import org.egov.infra.indexer.service.IndexerService;
import org.egov.infra.indexer.service.LegacyIndexService;
import org.egov.infra.indexer.service.ReindexService;
import org.egov.infra.indexer.util.IndexerConstants;
import org.egov.infra.indexer.util.IndexerUtils;
import org.egov.infra.indexer.validator.Validator;
import org.egov.infra.indexer.web.contract.LegacyIndexRequest;
import org.egov.infra.indexer.web.contract.Mapping.ConfigKeyEnum;
import org.egov.infra.indexer.web.contract.ReindexRequest;
import org.egov.tracer.KafkaConsumerErrorHandler;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.context.ApplicationContext;
import org.springframework.core.io.DefaultResourceLoader;
import org.springframework.http.ResponseEntity;
import org.springframework.kafka.config.KafkaListenerEndpointRegistry;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestTemplate;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class InfrastructureCoverageTest {

	@TempDir
	Path tempDir;

	@Test
	void indexerApplicationRunner_loadsYamlConfiguration() throws Exception {
		Path yaml = tempDir.resolve("indexer.yml");
		String yamlBody = """
				ServiceMaps:
				  serviceName: test
				  version: 1.0.0
				  mappings:
				    - topic: test-topic
				      configKey: INDEX
				      indexes:
				        - name: citizen-index
				          type: legacy
				""";
		Files.writeString(yaml, yamlBody);

		ApplicationContext ctx = mock(ApplicationContext.class);
		IndexerApplicationRunnerImpl runner = new IndexerApplicationRunnerImpl(new DefaultResourceLoader(), ctx);
		ReflectionTestUtils.setField(runner, "yamllist", yaml.toUri().toString());

		runner.readFiles();

		assertThat(runner.getMappingMaps()).containsKey("test-topic");
		assertThat(runner.getTopicMaps().get(ConfigKeyEnum.INDEX.toString())).contains("test-topic");
	}

	@Test
	void consumerConfigs_buildFactoriesAndTopicArrays() throws Exception {
		IndexerApplicationRunnerImpl runner = mock(IndexerApplicationRunnerImpl.class);
		when(runner.getTopicMaps()).thenReturn(new ConcurrentHashMap<>(java.util.Map.of(
				ConfigKeyEnum.INDEX.toString(), new ArrayList<>(List.of("core-topic")),
				ConfigKeyEnum.LEGACYINDEX.toString(), new ArrayList<>(List.of("legacy-topic")),
				ConfigKeyEnum.REINDEX.toString(), new ArrayList<>(List.of("reindex-topic")))));

		StoppingErrorHandler stopping = new StoppingErrorHandler(mock(KafkaListenerEndpointRegistry.class));
		KafkaConsumerErrorHandler kafkaError = mock(KafkaConsumerErrorHandler.class);

		BPACustomIndexConsumerConfig bpa = new BPACustomIndexConsumerConfig(stopping, kafkaError,
				mock(BPACustomIndexMessageListener.class), runner);
		ReflectionTestUtils.setField(bpa, "brokerAddress", "localhost:9092");
		ReflectionTestUtils.setField(bpa, "consumerGroup", "grp");
		ReflectionTestUtils.setField(bpa, "bpaCreateTopic", "bpa-create");
		ReflectionTestUtils.setField(bpa, "bpaUpdateTopic", "bpa-update");
		ReflectionTestUtils.setField(bpa, "bpaUpdateWorkflowTopic", "bpa-workflow");
		assertThat(bpa.setTopics()).contains("bpa-create");
		assertThat(bpa.consumerFactory()).isNotNull();
		assertThat(bpa.kafkaListenerContainerFactory()).isNotNull();
		assertThat(bpa.container()).isNotNull();

		PTCustomIndexConsumerConfig pt = new PTCustomIndexConsumerConfig(kafkaError,
				mock(PTCustomIndexMessageListener.class), runner);
		ReflectionTestUtils.setField(pt, "brokerAddress", "localhost:9092");
		ReflectionTestUtils.setField(pt, "consumerGroup", "grp");
		ReflectionTestUtils.setField(pt, "ptCreateTopic", "pt-create");
		ReflectionTestUtils.setField(pt, "ptUpdateTopic", "pt-update");
		ReflectionTestUtils.setField(pt, "ptLegacyTopic", "pt-legacy");
		pt.setTopics();
		assertThat(pt.container()).isNotNull();

		PGRCustomIndexConsumerConfig pgr = new PGRCustomIndexConsumerConfig(kafkaError,
				mock(PGRCustomIndexMessageListener.class));
		ReflectionTestUtils.setField(pgr, "brokerAddress", "localhost:9092");
		ReflectionTestUtils.setField(pgr, "consumerGroup", "grp");
		ReflectionTestUtils.setField(pgr, "pgrCreateTopic", "pgr-create");
		ReflectionTestUtils.setField(pgr, "pgrUpdateTopic", "pgr-update");
		ReflectionTestUtils.setField(pgr, "pgrLegacyTopic", "pgr-legacy");
		ReflectionTestUtils.setField(pgr, "pgrServicesCreateTopic", "pgr-sc");
		ReflectionTestUtils.setField(pgr, "pgrServicesLegacyTopic", "pgr-sl");
		ReflectionTestUtils.setField(pgr, "pgrServicesBatchCreateTopic", "pgr-sb");
		pgr.setTopics();
		assertThat(pgr.container()).isNotNull();

		CoreIndexConsumerConfig core = new CoreIndexConsumerConfig(kafkaError, mock(CoreIndexMessageListener.class),
				runner);
		ReflectionTestUtils.setField(core, "brokerAddress", "localhost:9092");
		ReflectionTestUtils.setField(core, "consumerGroup", "grp");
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
		assertThat(core.container()).isNotNull();

		LegacyIndexConsumerConfig legacy = new LegacyIndexConsumerConfig(kafkaError,
				mock(LegacyIndexMessageListener.class), runner);
		ReflectionTestUtils.setField(legacy, "brokerAddress", "localhost:9092");
		ReflectionTestUtils.setField(legacy, "consumerGroup", "grp");
		ReflectionTestUtils.setField(legacy, "legacyIndexTopic", "legacy-index");
		ReflectionTestUtils.setField(legacy, "ptLegacyTopic", "pt-legacy");
		ReflectionTestUtils.setField(legacy, "pgrLegacyTopic", "pgr-legacy");
		legacy.setTopics();
		assertThat(legacy.container()).isNotNull();

		ReindexConsumerConfig reindex = new ReindexConsumerConfig(kafkaError,
				mock(ReindexMessageListener.class), runner);
		ReflectionTestUtils.setField(reindex, "brokerAddress", "localhost:9092");
		ReflectionTestUtils.setField(reindex, "consumerGroup", "grp");
		ReflectionTestUtils.setField(reindex, "reindexTopic", "reindex-topic");
		reindex.setTopics();
		assertThat(reindex.container()).isNotNull();
	}

	@Test
	void messageListeners_delegateToServices() throws Exception {
		IndexerUtils utils = mock(IndexerUtils.class);
		when(utils.getObjectMapper()).thenReturn(new ObjectMapper());

		IndexerService indexerService = mock(IndexerService.class);
		LegacyIndexService legacyIndexService = mock(LegacyIndexService.class);
		ReindexService reindexService = mock(ReindexService.class);

		CoreIndexMessageListener core = new CoreIndexMessageListener(indexerService);
		core.onMessage(new ConsumerRecord<>("t", 0, 0L, "k", "{}"));
		verify(indexerService).esIndexer(eq("t"), eq("{}"));

		LegacyIndexMessageListener legacy = new LegacyIndexMessageListener(utils, legacyIndexService, indexerService);
		ReflectionTestUtils.setField(legacy, "legacyIndexTopic", "legacy");
		legacy.onMessage(new ConsumerRecord<>("other", 0, 0L, "k", "{}"));
		verify(indexerService).esIndexer(eq("other"), eq("{}"));

		IndexerService reindexIndexer = mock(IndexerService.class);
		ReindexMessageListener reindex = new ReindexMessageListener(utils, reindexService, reindexIndexer);
		ReflectionTestUtils.setField(reindex, "reindexTopic", "reindex");
		reindex.onMessage(new ConsumerRecord<>("other", 0, 0L, "k", "{}"));
		verify(reindexIndexer).esIndexer(eq("other"), eq("{}"));

		BPACustomIndexMessageListener bpa = new BPACustomIndexMessageListener(indexerService, utils,
				mock(BPACustomDecorator.class), mock(IndexerProducer.class));
		bpa.onMessage(new ConsumerRecord<>("bpa", 0, 0L, "k", "{\"RequestInfo\":{},\"BPA\":{}}"));
	}

	@Test
	void indexerConstants_kafkaStreams_indexerProducer_controller() {
		assertThat(IndexerConstants.ES_INDEX_HEADER_FORMAT).contains("index");

		@SuppressWarnings("unchecked")
		KafkaTemplate<String, Object> template = mock(KafkaTemplate.class);
		IndexerProducer producer = new IndexerProducer(template);
		producer.producer("topic", "value");
		producer.producer("topic", "key", "value");
		verify(template).send("topic", "value");
		verify(template).send("topic", "key", "value");

		ReindexService reindexService = mock(ReindexService.class);
		LegacyIndexService legacyIndexService = mock(LegacyIndexService.class);
		Validator validator = mock(Validator.class);
		IndexerController controller = new IndexerController(producer, reindexService, legacyIndexService, validator);

		RequestInfo requestInfo = RequestInfo.builder()
				.userInfo(User.builder().uuid("u").roles(List.of()).build())
				.build();
		ReindexRequest reindexRequest = new ReindexRequest();
		reindexRequest.setRequestInfo(requestInfo);
		reindexRequest.setTenantId("t");
		when(reindexService.createReindexJob(reindexRequest))
				.thenReturn(new org.egov.infra.indexer.web.contract.ReindexResponse());
		ResponseEntity<?> reindexResponse = controller.reIndexData(reindexRequest);
		assertThat(reindexResponse.getStatusCode().is2xxSuccessful()).isTrue();

		LegacyIndexRequest legacyIndexRequest = new LegacyIndexRequest();
		legacyIndexRequest.setRequestInfo(requestInfo);
		legacyIndexRequest.setTenantId("t");
		when(legacyIndexService.createLegacyindexJob(legacyIndexRequest))
				.thenReturn(new org.egov.infra.indexer.web.contract.LegacyIndexResponse());
		assertThat(controller.legacyIndexData(legacyIndexRequest).getStatusCode().is2xxSuccessful()).isTrue();

		assertThat(controller.produceIndexJson("topic", java.util.Map.of("a", 1)).getStatusCode().is2xxSuccessful()).isTrue();
		assertThat(new KafkaStreamsConfig()).isNotNull();
		assertThat(new BPACustomDecorator(mock(RestTemplate.class), new ObjectMapper())).isNotNull();
		assertThat(new PGRCustomDecorator(mock(IndexerUtils.class), mock(RestTemplate.class))).isNotNull();
		assertThat(new PTCustomDecorator(mock(RestTemplate.class))).isNotNull();
		assertThat(new Validator(mock(IndexerApplicationRunnerImpl.class), mock(IndexerUtils.class), mock(BulkIndexer.class)))
				.isNotNull();
	}
}