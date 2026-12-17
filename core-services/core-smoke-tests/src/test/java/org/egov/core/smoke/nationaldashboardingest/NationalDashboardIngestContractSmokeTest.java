package org.egov.core.smoke.nationaldashboardingest;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.yaml.snakeyaml.Yaml;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Offline checks that published OpenAPI contracts stay aligned with controller mappings and
 * {@code services.yaml} without contacting a live gateway.
 */
@Tag("offline")
class NationalDashboardIngestContractSmokeTest {

    private static final String SERVICE_NAME = "national-dashboard-ingest";
    private static final Set<String> EXPECTED_POST_PATHS = Set.of(
            "/metric/_ingest",
            "/masterdata/_ingest",
            "/bulk/v1/_init",
            "/email/_sendEmail"
    );

    private static final Map<String, Set<String>> EXPECTED_RESPONSE_CODES = Map.of(
            "/metric/_ingest", Set.of("200", "400"),
            "/masterdata/_ingest", Set.of("200", "400"),
            "/bulk/v1/_init", Set.of("200", "400", "500"),
            "/email/_sendEmail", Set.of("200", "400")
    );

    @Test
    void docsAndBundledContractsMatch() throws IOException {
        Path moduleRoot = coreServicesRoot().resolve("national-dashboard-ingest");
        Path docsContract = coreServicesRoot().resolve("docs/national-dashboard-ingest.yml");
        Path resourceContract = moduleRoot.resolve("src/main/resources/national-dashboard-ingest-contract.yml");

        assertThat(docsContract).exists();
        assertThat(resourceContract).exists();

        String docs = Files.readString(docsContract, StandardCharsets.UTF_8);
        String bundled = Files.readString(resourceContract, StandardCharsets.UTF_8);
        assertThat(docs).isEqualTo(bundled);
    }

    @Test
    void contractDocumentsAllControllerEndpoints() throws IOException {
        Path resourceContract = coreServicesRoot()
                .resolve("national-dashboard-ingest/src/main/resources/national-dashboard-ingest-contract.yml");
        Map<String, Object> openapi = loadYaml(resourceContract);

        @SuppressWarnings("unchecked")
        Map<String, Object> paths = (Map<String, Object>) openapi.get("paths");
        assertThat(paths).isNotNull();
        assertThat(paths.keySet()).containsAll(EXPECTED_POST_PATHS);

        for (String path : EXPECTED_POST_PATHS) {
            @SuppressWarnings("unchecked")
            Map<String, Object> pathItem = (Map<String, Object>) paths.get(path);
            assertThat(pathItem).containsKey("post");

            @SuppressWarnings("unchecked")
            Map<String, Object> post = (Map<String, Object>) pathItem.get("post");
            @SuppressWarnings("unchecked")
            Map<String, Object> responses = (Map<String, Object>) post.get("responses");
            assertThat(responses.keySet()).containsAll(EXPECTED_RESPONSE_CODES.get(path));
        }
    }

    @Test
    void servicesCatalogListsNationalDashboardIngestContract() throws IOException {
        Path servicesYaml = Path.of("src/test/resources/services.yaml").toAbsolutePath().normalize();
        if (!Files.exists(servicesYaml)) {
            servicesYaml = coreServicesRoot()
                    .resolve("core-smoke-tests/src/test/resources/services.yaml");
        }
        Map<String, Object> root = loadYaml(servicesYaml);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> services = (List<Map<String, Object>>) root.get("services");

        Map<String, Object> ndi = services.stream()
                .filter(entry -> SERVICE_NAME.equals(entry.get("name")))
                .findFirst()
                .orElseThrow();

        assertThat(ndi.get("basePath")).isEqualTo("/national-dashboard");
        assertThat(ndi.get("contractFile")).isEqualTo("national-dashboard-ingest-contract.yml");

        @SuppressWarnings("unchecked")
        List<String> confirmed = (List<String>) ndi.get("confirmedPostPaths");
        assertThat(confirmed).containsExactlyInAnyOrder(
                "metric/_ingest",
                "masterdata/_ingest",
                "bulk/v1/_init",
                "email/_sendEmail"
        );
    }

    @Test
    void ingestRequestModelsArrayPayload() throws IOException {
        Path resourceContract = coreServicesRoot()
                .resolve("national-dashboard-ingest/src/main/resources/national-dashboard-ingest-contract.yml");
        Map<String, Object> openapi = loadYaml(resourceContract);
        @SuppressWarnings("unchecked")
        Map<String, Object> components = (Map<String, Object>) openapi.get("components");
        @SuppressWarnings("unchecked")
        Map<String, Object> schemas = (Map<String, Object>) components.get("schemas");
        @SuppressWarnings("unchecked")
        Map<String, Object> ingestRequest = (Map<String, Object>) schemas.get("IngestRequest");
        @SuppressWarnings("unchecked")
        Map<String, Object> properties = (Map<String, Object>) ingestRequest.get("properties");
        @SuppressWarnings("unchecked")
        Map<String, Object> dataProperty = (Map<String, Object>) properties.get("Data");

        assertThat(dataProperty.get("type")).isEqualTo("array");
        assertThat(dataProperty.get("minItems")).isEqualTo(1);
        assertThat(dataProperty.get("maxItems")).isEqualTo(200);
    }

    private static Path coreServicesRoot() {
        Path cwd = Path.of("").toAbsolutePath().normalize();
        if (cwd.endsWith("core-smoke-tests")) {
            return cwd.getParent();
        }
        return cwd.resolve("core-services").normalize();
    }

    private static Map<String, Object> loadYaml(Path path) throws IOException {
        try (InputStream in = Files.newInputStream(path)) {
            Object loaded = new Yaml().load(in);
            if (!(loaded instanceof Map<?, ?> map)) {
                throw new IllegalStateException("Expected YAML map in " + path);
            }
            @SuppressWarnings("unchecked")
            Map<String, Object> result = (Map<String, Object>) map;
            return result;
        }
    }
}