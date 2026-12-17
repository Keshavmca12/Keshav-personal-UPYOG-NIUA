package org.egov.smoke.gateway;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.junit.Test;
import org.yaml.snakeyaml.Yaml;

public class GatewayContractSmokeTest {

	private static final Set<String> DOCUMENTED_PATHS = Set.of(
			"/health",
			"/promethus",
			"/info");

	@Test
	@SuppressWarnings("unchecked")
	public void contractYamlIsWellFormedAndHealthPathsDocumented() throws Exception {
		Path contractPath = Paths.get("..", "docs", "gateway-contract.yml").normalize();
		assertThat(Files.exists(contractPath)).isTrue();

		Yaml yaml = new Yaml();
		Map<String, Object> document;
		try (InputStream in = Files.newInputStream(contractPath)) {
			document = yaml.load(in);
		}

		assertThat(document).containsKeys("swagger", "paths");
		assertThat(document.get("swagger")).isEqualTo("2.0");

		Map<String, Object> paths = (Map<String, Object>) document.get("paths");
		Set<String> contractPaths = new HashSet<>(paths.keySet());

		assertThat(contractPaths).containsAll(DOCUMENTED_PATHS);
	}

	@Test
	@SuppressWarnings("unchecked")
	public void contractDocumentsPrometheusPath() throws Exception {
		Path contractPath = Paths.get("..", "docs", "gateway-contract.yml").normalize();
		Yaml yaml = new Yaml();
		Map<String, Object> document;
		try (InputStream in = Files.newInputStream(contractPath)) {
			document = yaml.load(in);
		}
		Map<String, Object> paths = (Map<String, Object>) document.get("paths");
		Map<String, Object> promPath = (Map<String, Object>) paths.get("/promethus");
		Map<String, Object> get = (Map<String, Object>) promPath.get("get");
		Map<String, Object> responses = (Map<String, Object>) get.get("responses");
		assertThat(get.get("summary")).isNotNull();
		assertThat(responses).containsKey("200");
	}

}