package org.egov.infra.indexer.util;

import org.egov.infra.indexer.consumer.config.ReindexConsumerConfig;
import org.egov.infra.indexer.producer.IndexerProducer;
import org.egov.infra.indexer.web.contract.FilterMapping;
import org.egov.infra.indexer.web.contract.Index;
import org.egov.infra.indexer.web.contract.UriMapping;
import org.json.JSONArray;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.client.RestTemplate;

import java.lang.reflect.Method;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class IndexerUtilsBranchCompletionTest {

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
		org.springframework.test.util.ReflectionTestUtils.setField(indexerUtils, "defaultVersion", "1.0.0");
		org.springframework.test.util.ReflectionTestUtils.setField(indexerUtils, "esHostUrl", "http://es-host/");
		org.springframework.test.util.ReflectionTestUtils.setField(indexerUtils, "pollInterval", "1");
		org.springframework.test.util.ReflectionTestUtils.setField(indexerUtils, "timezone", "UTC");
		org.springframework.test.util.ReflectionTestUtils.setField(indexerUtils, "esUsername", "elastic");
		org.springframework.test.util.ReflectionTestUtils.setField(indexerUtils, "esPassword", "secret");
		Method init = IndexerUtils.class.getDeclaredMethod("init");
		init.setAccessible(true);
		init.invoke(indexerUtils);
	}

	@Test
	void buildUri_emptyPath_usesNullPathSegment() {
		UriMapping mapping = UriMapping.builder().path("").queryParam("a=$.missing").build();
		assertThat(indexerUtils.buildUri(mapping, "{}")).isNotNull();
	}

	@Test
	void buildUri_queryParamList_joinsWithComma() {
		UriMapping mapping = UriMapping.builder()
				.path("/items")
				.queryParam("ids=$.ids")
				.build();
		String uri = indexerUtils.buildUri(mapping, "{\"ids\":[\"a\",\"b\"]}");
		assertThat(uri).contains("ids=a,b");
	}

	@Test
	void buildUri_missingQueryJsonPath_skipsBadParam() {
		UriMapping mapping = UriMapping.builder()
				.path("/x")
				.queryParam("a=$.missing,b=OK")
				.build();
		assertThat(indexerUtils.buildUri(mapping, "{}")).contains("b=OK");
	}

	@Test
	void buildFilter_bracketWrappedValue_stripsBrackets() {
		UriMapping mapping = UriMapping.builder()
				.filter("c=$c")
				.filterMapping(List.of(FilterMapping.builder().variable("$c").valueJsonpath("$.codes").build()))
				.build();
		assertThat(indexerUtils.buildFilter(mapping, "{\"codes\":[\"X\"]}"))
				.contains("c=")
				.contains("X");
	}

	@Test
	void transformData_nullJsonLiteral_skipsEntry() throws Exception {
		Index index = new Index();
		JSONArray input = new JSONArray("[\"null\"]");
		JSONArray result = indexerUtils.transformData(index, input);
		assertThat(result).isSameAs(input);
	}
}