package org.egov.core.smoke;

import org.egov.core.smoke.support.ContractPaths;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.yaml.snakeyaml.Yaml;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Offline smoke checks for egov-user (no live gateway / BASE_URL required).
 */
@Tag("offline")
class EgovUserOfflineSmokeTest {

    private static final Set<String> CONTRACT_PATHS = Set.of(
            "/_create",
            "/_search",
            "/citizen/_create",
            "/users/v2/_login",
            "/oauth/token",
            "/profile/_search",
            "/password/_update");

    @Test
    void servicesYaml_registersEgovUserBasePath() {
        Map<String, Object> root = loadYamlResource("/services.yaml");
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> services = (List<Map<String, Object>>) root.get("services");
        Map<String, Object> user = services.stream()
                .filter(s -> "egov-user".equals(s.get("name")))
                .findFirst()
                .orElseThrow();
        assertThat(user.get("basePath")).isEqualTo("/user");
    }

    @Test
    void swaggerContract_exposesCoreUserAndOAuthPaths() throws Exception {
        Path moduleDir = Path.of("").toAbsolutePath();
        if (!moduleDir.endsWith("core-smoke-tests")) {
            moduleDir = moduleDir.resolve("core-services/core-smoke-tests");
        }
        Path contract = ContractPaths.resolveEgovUserContract(moduleDir);
        Object loaded = new Yaml().load(ContractPaths.read(contract));
        assertThat(loaded).isInstanceOf(Map.class);
        @SuppressWarnings("unchecked")
        Map<String, Object> spec = (Map<String, Object>) loaded;
        assertThat(spec.get("basePath")).isEqualTo("/user");
        @SuppressWarnings("unchecked")
        Map<String, Object> paths = (Map<String, Object>) spec.get("paths");
        assertThat(paths.keySet()).containsAll(CONTRACT_PATHS);
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> loadYamlResource(String name) {
        Object loaded = new Yaml().load(EgovUserOfflineSmokeTest.class.getResourceAsStream(name));
        assertThat(loaded).isInstanceOf(Map.class);
        return (Map<String, Object>) loaded;
    }
}