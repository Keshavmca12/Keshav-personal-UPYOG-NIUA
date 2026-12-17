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

/**
 * Local smoke checks for tenant service that do not need BASE_URL or credentials.
 */
@Tag("offline")
class TenantOfflineSmokeTest {

	private static final Set<String> CONTRACT_PATHS = Set.of(
			"/v1/tenant/_search",
			"/v1/tenant/_create",
			"/v1/tenant/_update");

	@Test
	void servicesYaml_registersTenantBasePath() {
		Map<String, Object> root = loadYamlResource("/services.yaml");
		@SuppressWarnings("unchecked")
		List<Map<String, Object>> services = (List<Map<String, Object>>) root.get("services");
		Map<String, Object> tenant = services.stream()
				.filter(s -> "tenant".equals(s.get("name")))
				.findFirst()
				.orElseThrow();
		assertThat(tenant.get("basePath")).isEqualTo("/tenant");
	}

	@Test
	void openapiContract_matchesTenantController() throws IOException {
		Path contract = Path.of("").toAbsolutePath()
				.resolve("../docs/tenant-contract.yml")
				.normalize();
		assertThat(Files.exists(contract)).as("contract at %s", contract).isTrue();
		Object loaded = new Yaml().load(Files.readString(contract));
		assertThat(loaded).isInstanceOf(Map.class);
		@SuppressWarnings("unchecked")
		Map<String, Object> paths = (Map<String, Object>) ((Map<String, Object>) loaded).get("paths");
		assertThat(paths.keySet()).containsAll(CONTRACT_PATHS);
		@SuppressWarnings("unchecked")
		Map<String, Object> createPost = (Map<String, Object>) ((Map<String, Object>) paths.get("/v1/tenant/_create")).get("post");
		Map<?, ?> responses = (Map<?, ?>) createPost.get("responses");
		assertThat(responses.containsKey("200")).isTrue();
		assertThat(responses.containsKey("400")).isTrue();
	}

	@SuppressWarnings("unchecked")
	private static Map<String, Object> loadYamlResource(String name) {
		InputStream in = TenantOfflineSmokeTest.class.getResourceAsStream(name);
		assertThat(in).isNotNull();
		return new Yaml().load(in);
	}
}