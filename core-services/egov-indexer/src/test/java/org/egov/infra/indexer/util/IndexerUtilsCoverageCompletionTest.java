package org.egov.infra.indexer.util;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.jayway.jsonpath.Configuration;
import com.jayway.jsonpath.DocumentContext;
import com.jayway.jsonpath.JsonPath;
import com.jayway.jsonpath.Option;
import org.egov.infra.indexer.consumer.config.ReindexConsumerConfig;
import org.egov.infra.indexer.producer.IndexerProducer;
import org.egov.infra.indexer.web.contract.APIDetails;
import org.egov.infra.indexer.web.contract.Index;
import org.egov.infra.indexer.web.contract.ReindexRequest;
import org.egov.infra.indexer.web.contract.UriMapping;
import org.json.JSONArray;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestTemplate;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class IndexerUtilsCoverageCompletionTest {

	@Mock
	private RestTemplate restTemplate;
	@Mock
	private ReindexConsumerConfig kafkaConsumerConfig;
	@Mock
	private IndexerProducer producer;

	private IndexerUtils indexerUtils;

	@BeforeEach
	void setUp() throws Exception {
		indexerUtils = new IndexerUtils(restTemplate, kafkaConsumerConfig, producer);
		ReflectionTestUtils.setField(indexerUtils, "defaultVersion", "1.0.0");
		ReflectionTestUtils.setField(indexerUtils, "esHostUrl", "http://es-host/");
		ReflectionTestUtils.setField(indexerUtils, "pollInterval", "1");
		ReflectionTestUtils.setField(indexerUtils, "mdmsHost", "http://mdms/");
		ReflectionTestUtils.setField(indexerUtils, "mdmsEndpoint", "/mdms-v2/v1/_search");
		ReflectionTestUtils.setField(indexerUtils, "serviceHost", "http://service/");
		ReflectionTestUtils.setField(indexerUtils, "timezone", "UTC");
		ReflectionTestUtils.setField(indexerUtils, "esUsername", "elastic");
		ReflectionTestUtils.setField(indexerUtils, "esPassword", "secret");
		Method init = IndexerUtils.class.getDeclaredMethod("init");
		init.setAccessible(true);
		init.invoke(indexerUtils);
	}

	@Test
	void pullArrayOutOfString_extractsBracketedArray() {
		assertThat(indexerUtils.pullArrayOutOfString("prefix:[{\"a\":1}]")).startsWith("[");
	}

	@Test
	void fetchMdmsData_postsToMdmsAndReturnsBody() {
		when(restTemplate.postForObject(anyString(), any(), eq(Map.class))).thenReturn(Map.of("MdmsRes", Map.of()));
		Object result = indexerUtils.fetchMdmsData("/mdms/", "t1", "BPA", "AppType", "filter");
		assertThat(result).isNotNull();
	}

	@Test
	void esHelperMethods_buildUrlsAndBodies() {
		ReindexRequest request = ReindexRequest.builder()
				.index("idx")
				.type("type")
				.tenantId("t1")
				.build();
		assertThat(indexerUtils.getESSearchURL(request)).contains("idx");
		assertThat(indexerUtils.getESSettingsURL(request)).contains("_settings");
		assertThat(indexerUtils.getESSearchBody(0, 10)).isNotNull();
		assertThat(indexerUtils.getESSettingsBody(100)).isNotNull();
	}

	@Test
	void transformData_maskFields_addTimeStamp_encode() throws Exception {
		Index index = new Index();
		index.setTimeStampField("$.ts");
		index.setFieldsToBeMasked(List.of("$.secret"));
		JSONArray input = new JSONArray("[{\"id\":\"1\",\"ts\":15534533434000,\"secret\":\"x\"}]");
		JSONArray out = indexerUtils.transformData(index, input);
		assertThat(out.length()).isEqualTo(1);

		Configuration conf = Configuration.defaultConfiguration().addOptions(Option.SUPPRESS_EXCEPTIONS);
		DocumentContext ctx = JsonPath.using(conf).parse("{\"secret\":\"val\",\"ts\":1}");
		DocumentContext masked = indexerUtils.maskFields(index, ctx);
		DocumentContext stamped = indexerUtils.addTimeStamp(index, masked);
		assertThat(stamped.jsonString()).contains("@timestamp");

		assertThat(indexerUtils.encode("{\"a\":1}")).isNotBlank();
	}

	@Test
	void utilityMethods_splitCamelCase_convertEpoch_getSemVer_credentials() {
		assertThat(indexerUtils.splitCamelCase("camelCase")).contains(" ");
		assertThat(indexerUtils.convertEpochToLong("15534533434000")).isNotBlank();
		assertThat(indexerUtils.getSemVer("1.2.3")).isNotNull();
		assertThat(indexerUtils.getESEncodedCredentials()).isNotBlank();
		assertThat(indexerUtils.getObjectMapper()).isNotNull();
		assertThat(indexerUtils.getObjectMapperWithNull()).isNotNull();
		assertThat(indexerUtils.getAuditDetails("user", true).getCreatedBy()).isEqualTo("user");
	}

	@Test
	void buildPagedUriForLegacyIndex_withTenant() {
		var pagination = org.egov.infra.indexer.web.contract.PaginationDetails.builder()
				.offsetKey("offset")
				.sizeKey("size")
				.build();
		var api = APIDetails.builder()
				.uri("/search")
				.tenantIdForOpenSearch("t1")
				.paginationDetails(pagination)
				.build();
		assertThat(indexerUtils.buildPagedUriForLegacyIndex(api, 1, 5)).contains("tenantId=t1");
	}

	@Test
	void orchestrateListenerOnESHealth_whenEsDown_keepsListenerPaused() throws Exception {
		when(restTemplate.exchange(anyString(), eq(HttpMethod.GET), any(HttpEntity.class), eq(Map.class)))
				.thenThrow(new RuntimeException("down"));
		indexerUtils.orchestrateListenerOnESHealth();
		Thread.sleep(1200);
		org.mockito.Mockito.verify(kafkaConsumerConfig).pauseContainer();
	}

	@Test
	void pushToKafka_propertyIndex_publishesEnrichedTopic() throws Exception {
		ReflectionTestUtils.setField(indexerUtils, "topicPushEnable", Boolean.TRUE);
		Index index = new Index();
		index.setName("property-index");
		indexerUtils.pushToKafka("k", "{\"id\":\"p-1\",\"propertyDetail\":{}}", index);
		org.mockito.Mockito.verify(producer).producer(eq("property-index-enriched"), eq("k"), any());
	}

	@Test
	void pushCollectionToDSSTopic_paymentIndex_publishesToDss() throws Exception {
		ReflectionTestUtils.setField(indexerUtils, "dssTopicPushEnabled", Boolean.TRUE);
		ReflectionTestUtils.setField(indexerUtils, "dssTopicForCollection", "dss-collection");
		Index index = new Index();
		index.setName("payment-index");
		indexerUtils.pushCollectionToDSSTopic("pay-1", "{\"amount\":1}", index);
		org.mockito.Mockito.verify(producer, org.mockito.Mockito.atLeastOnce()).producer(eq("dss-collection"), any());
	}

	@Test
	void getSemVer_unexpectedCharacter_returnsDefault() {
		assertThat(indexerUtils.getSemVer("not a semver !")).isNotNull();
	}

	@Test
	void buildFilter_replacesVariables() {
		UriMapping mapping = UriMapping.builder()
				.filter("code=$code AND active=$active")
				.filterMapping(List.of(
						org.egov.infra.indexer.web.contract.FilterMapping.builder()
								.variable("$code").valueJsonpath("$.code").build(),
						org.egov.infra.indexer.web.contract.FilterMapping.builder()
								.variable("$active").valueJsonpath("$.active").build()))
				.build();
		assertThat(indexerUtils.buildFilter(mapping, "{\"code\":\"PT\",\"active\":true}")).contains("PT");
	}
}