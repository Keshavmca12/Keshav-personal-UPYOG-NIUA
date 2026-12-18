package org.egov.smoke.accesscontrol;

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

public class AccessControlContractSmokeTest {

	private static final String CONTEXT_PATH = "/access";
	private static final Set<String> IMPLEMENTED_SUFFIXES = Set.of(
			"/v1/actions/_search",
			"/v1/actions/_list",
			"/v1/actions/_get",
			"/v1/actions/mdms/_get",
			"/v1/actions/_validate",
			"/v1/actions/_authorize",
			"/v1/actions/_create",
			"/v1/actions/_update",
			"/v1/roles/_search",
			"/v1/roles/_create",
			"/v1/roles/_update",
			"/v1/role-actions/_create");

	@Test
	@SuppressWarnings("unchecked")
	public void contractYamlIsWellFormedAndCorePathsDocumented() throws Exception {
		Path contractPath = Paths.get("..", "docs", "access-control-contract.yml").normalize();
		assertThat(Files.exists(contractPath)).isTrue();

		Yaml yaml = new Yaml();
		Map<String, Object> document;
		try (InputStream in = Files.newInputStream(contractPath)) {
			document = yaml.load(in);
		}

		assertThat(document).containsKeys("swagger", "paths");
		assertThat(document.get("swagger")).isEqualTo("2.0");

		Map<String, Object> paths = (Map<String, Object>) document.get("paths");
		Set<String> contractSuffixes = paths.keySet().stream()
				.map(key -> key.startsWith(CONTEXT_PATH) ? key.substring(CONTEXT_PATH.length()) : key)
				.collect(Collectors.toCollection(HashSet::new));

		Set<String> shared = new HashSet<>(IMPLEMENTED_SUFFIXES);
		shared.retainAll(contractSuffixes);
		assertThat(shared).contains(
				"/v1/actions/_search",
				"/v1/actions/_create",
				"/v1/actions/_update",
				"/v1/actions/_validate",
				"/v1/roles/_search",
				"/v1/roles/_create",
				"/v1/roles/_update",
				"/v1/role-actions/_create");

		Set<String> implementationOnly = new HashSet<>(IMPLEMENTED_SUFFIXES);
		implementationOnly.removeAll(contractSuffixes);
		assertThat(implementationOnly).isEmpty();
		assertThat(contractSuffixes).containsAll(IMPLEMENTED_SUFFIXES);
	}

	@Test
	@SuppressWarnings("unchecked")
	public void contractDocumentsStandardActionCreatePath() throws Exception {
		Path contractPath = Paths.get("..", "docs", "access-control-contract.yml").normalize();
		Yaml yaml = new Yaml();
		Map<String, Object> document;
		try (InputStream in = Files.newInputStream(contractPath)) {
			document = yaml.load(in);
		}
		Map<String, Object> paths = (Map<String, Object>) document.get("paths");
		Map<String, Object> createPath = (Map<String, Object>) paths.get(CONTEXT_PATH + "/v1/actions/_create");
		Map<String, Object> post = (Map<String, Object>) createPath.get("post");
		Map<String, Object> responses = (Map<String, Object>) post.get("responses");
		assertThat(post.get("summary")).isNotNull();
		assertThat(responses).containsKeys("200", "400");
	}

}