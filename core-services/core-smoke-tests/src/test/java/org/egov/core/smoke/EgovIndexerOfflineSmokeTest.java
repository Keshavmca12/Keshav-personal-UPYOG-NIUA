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
 * Local smoke checks for egov-indexer that do not need BASE_URL or credentials.
 */
@Tag("offline")
class EgovIndexerOfflineSmokeTest {

    private static final Set<String> CONTRACT_PATHS = Set.of(
            "/index-operations/_legacyindex",
            "/index-operations/_reindex",
            "/index-operations/{key}/_index");

    @Test
    void servicesYaml_registersEgovIndexerBasePath() {
        Map<String, Object> root = loadYamlResource("/services.yaml");
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> services = (List<Map<String, Object>>) root.get("services");
        Map<String, Object> indexer = services.stream()
                .filter(s -> "egov-indexer".equals(s.get("name")))
                .findFirst()
                .orElseThrow();
        assertThat(indexer.get("basePath")).isEqualTo("/egov-indexer");
    }

    @Test
    void openapiContract_matchesIndexOperationsController() throws IOException {
        Path contract = ContractPaths.resolveEgovIndexerContract(Path.of("").toAbsolutePath());
        assertThat(Files.exists(contract)).as("contract at %s", contract).isTrue();
        Object loaded = new Yaml().load(Files.readString(contract));
        assertThat(loaded).isInstanceOf(Map.class);
        @SuppressWarnings("unchecked")
        Map<String, Object> paths = (Map<String, Object>) ((Map<String, Object>) loaded).get("paths");
        assertThat(paths.keySet()).containsAll(CONTRACT_PATHS);
        @SuppressWarnings("unchecked")
        Map<String, Object> reindexPost = (Map<String, Object>) ((Map<String, Object>) paths.get("/index-operations/_reindex")).get("post");
        Map<?, ?> responses = (Map<?, ?>) reindexPost.get("responses");
        assertThat(responses.containsKey(200)).isTrue();
        assertThat(responses.containsKey(400)).isTrue();
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> loadYamlResource(String name) {
        InputStream in = EgovIndexerOfflineSmokeTest.class.getResourceAsStream(name);
        assertThat(in).isNotNull();
        return new Yaml().load(in);
    }
}