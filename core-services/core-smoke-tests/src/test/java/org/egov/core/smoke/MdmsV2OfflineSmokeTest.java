package org.egov.core.smoke;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.yaml.snakeyaml.Yaml;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/** Offline smoke checks for mdms-v2 contract alignment (no live cluster). */
@Tag("offline")
class MdmsV2OfflineSmokeTest {

	private static final Set<String> CONTRACT_PATHS = Set.of(
			"/v1/_search",
			"/v2/_search",
			"/v2/_create/{schemaCode}",
			"/v2/_update/{schemaCode}",
			"/v2/_delete/{schemaCode}",
			"/schema/v1/_create",
			"/schema/v1/_search",
			"/schema/v1/_delete",
			"/schema/v1/_update",
			"/v1/config/_create",
			"/v1/config/_search",
			"/v1/config/_update",
			"/v1/config/_action");

	@Test
	void servicesYaml_registersMdmsV2BasePath() {
		Map<String, Object> root = loadYamlResource("/services.yaml");
		@SuppressWarnings("unchecked")
		List<Map<String, Object>> services = (List<Map<String, Object>>) root.get("services");
		Map<String, Object> mdms = services.stream()
				.filter(s -> "mdms-v2".equals(s.get("name")))
				.findFirst()
				.orElseThrow();
		assertThat(mdms.get("basePath")).isEqualTo("/mdms-v2");
	}

	@Test
	void openapiContract_matchesMdmsControllers() throws IOException {
		Path contract = Path.of("").toAbsolutePath()
				.resolve("../mdms-v2/src/main/resources/mdms-v2-contract.yml")
				.normalize();
		assertThat(Files.exists(contract)).as("contract at %s", contract).isTrue();
		Object loaded = new Yaml().load(Files.readString(contract));
		@SuppressWarnings("unchecked")
		Map<String, Object> paths = (Map<String, Object>) ((Map<String, Object>) loaded).get("paths");
		assertThat(paths.keySet()).containsAll(CONTRACT_PATHS);
		@SuppressWarnings("unchecked")
		Map<String, Object> searchPost = (Map<String, Object>) ((Map<String, Object>) paths.get("/v1/_search")).get("post");
		Map<?, ?> responses = (Map<?, ?>) searchPost.get("responses");
		assertThat(responses.containsKey(200) || responses.containsKey("200")).isTrue();
		assertThat(responses.containsKey(400) || responses.containsKey("400")).isTrue();
	}

	@SuppressWarnings("unchecked")
	private static Map<String, Object> loadYamlResource(String name) {
		InputStream in = MdmsV2OfflineSmokeTest.class.getResourceAsStream(name);
		assertThat(in).isNotNull();
		return new Yaml().load(in);
	}
}