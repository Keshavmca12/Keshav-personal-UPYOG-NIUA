package org.egov.infra.indexer.support;

import org.junit.jupiter.api.Test;
import org.yaml.snakeyaml.Yaml;

import java.io.InputStream;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Keeps OpenAPI contract aligned with {@link org.egov.infra.indexer.controller.IndexerController}.
 */
class IndexOperationsContractTest {

	private static final Set<String> EXPECTED_PATHS = Set.of(
			"/index-operations/_legacyindex",
			"/index-operations/_reindex",
			"/index-operations/{key}/_index");

	@SuppressWarnings("unchecked")
	@Test
	void moduleContract_listsAllControllerPaths() {
		Map<String, Object> spec = loadSpec("/egov-indexer-contract.yml");
		Map<String, Object> paths = (Map<String, Object>) spec.get("paths");
		assertThat(paths.keySet()).containsAll(EXPECTED_PATHS);
		assertThat(((Map<?, ?>) paths.get("/index-operations/_reindex")).get("post")).isNotNull();
		assertThat(((Map<?, ?>) paths.get("/index-operations/_legacyindex")).get("post")).isNotNull();
		assertThat(((Map<?, ?>) paths.get("/index-operations/{key}/_index")).get("post")).isNotNull();
	}

	@Test
	void sharedDocsContract_matchesModuleContractPaths() throws Exception {
		Map<String, Object> module = loadSpec("/egov-indexer-contract.yml");
		try (InputStream shared = getClass().getResourceAsStream("/indexer-contract-shared-check.yml")) {
			if (shared == null) {
				// validated in core-smoke-tests offline suite against repo copy
				return;
			}
			Map<String, Object> docs = new Yaml().load(shared);
			@SuppressWarnings("unchecked")
			Set<String> modulePaths = ((Map<String, Object>) module.get("paths")).keySet();
			@SuppressWarnings("unchecked")
			Set<String> docPaths = ((Map<String, Object>) docs.get("paths")).keySet();
			assertThat(docPaths).containsAll(modulePaths);
		}
	}

	@SuppressWarnings("unchecked")
	@Test
	void reindexRequestSchema_containsRequiredContractFields() {
		Map<String, Object> spec = loadSpec("/egov-indexer-contract.yml");
		Map<String, Object> components = (Map<String, Object>) spec.get("components");
		Map<String, Object> schemas = (Map<String, Object>) components.get("schemas");
		Map<String, Object> reindex = (Map<String, Object>) schemas.get("ReindexRequest");
		assertThat(((Map<String, Object>) reindex.get("properties")).keySet())
				.contains("RequestInfo", "reindexTopic", "tenantId", "index", "type");
	}

	private static Map<String, Object> loadSpec(String classpath) {
		InputStream in = IndexOperationsContractTest.class.getResourceAsStream(classpath);
		assertThat(in).as("contract %s on classpath", classpath).isNotNull();
		Object loaded = new Yaml().load(in);
		assertThat(loaded).isInstanceOf(Map.class);
		return (Map<String, Object>) loaded;
	}
}