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

@Tag("offline")
class GisServiceOfflineSmokeTest {

    private static final Set<String> CONTRACT_PATHS = Set.of(
            "/{businessService}/points/_search",
            "/{businessService}/polygons/_search",
            "/business-services");

    @Test
    void servicesYaml_registersGisServiceBasePath() {
        Map<String, Object> root = loadYamlResource("/services.yaml");
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> services = (List<Map<String, Object>>) root.get("services");
        Map<String, Object> gis = services.stream()
                .filter(s -> "gis-service".equals(s.get("name")))
                .findFirst()
                .orElseThrow();
        assertThat(gis.get("basePath")).isEqualTo("/gis-service");
    }

    @Test
    void openapiContract_matchesGisController() throws IOException {
        Path contract = Path.of("").toAbsolutePath()
                .resolve("../gis-service/src/main/resources/gis-service-contract.yml")
                .normalize();
        assertThat(Files.exists(contract)).as("contract at %s", contract).isTrue();
        Object loaded = new Yaml().load(Files.readString(contract));
        assertThat(loaded).isInstanceOf(Map.class);
        @SuppressWarnings("unchecked")
        Map<String, Object> paths = (Map<String, Object>) ((Map<String, Object>) loaded).get("paths");
        assertThat(paths.keySet()).containsAll(CONTRACT_PATHS);
        @SuppressWarnings("unchecked")
        Map<String, Object> pointsPost = (Map<String, Object>) ((Map<String, Object>) paths
                .get("/{businessService}/points/_search")).get("post");
        Map<?, ?> responses = (Map<?, ?>) pointsPost.get("responses");
        assertThat(responses.containsKey("200")).isTrue();
        assertThat(responses.containsKey("400")).isTrue();
        assertThat(responses.containsKey("500")).isTrue();
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> loadYamlResource(String name) {
        InputStream in = GisServiceOfflineSmokeTest.class.getResourceAsStream(name);
        assertThat(in).isNotNull();
        return new Yaml().load(in);
    }
}