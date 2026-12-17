package org.egov.smoke.egovuser;

import org.junit.jupiter.api.Test;
import org.yaml.snakeyaml.Yaml;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Verifies published API contract matches implemented controller route suffixes (under context-path /user).
 */
class EgovUserContractSmokeTest {

    private static final Set<String> REQUIRED_PATHS = Set.of(
            "/citizen/_create",
            "/users/_createnovalidate",
            "/_search",
            "/v1/_search",
            "/_details",
            "/users/_updatenovalidate",
            "/profile/_update",
            "/password/_update",
            "/password/nologin/_update",
            "/oauth/token",
            "/oauth/introspect",
            "/oauth/revoke",
            "/_logout",
            "/_createAddress",
            "/_getAddress",
            "/_updateAddress",
            "/users/v2/_create",
            "/users/v2/_update",
            "/users/v2/_search",
            "/digilocker/oauth/token"
    );

    @Test
    void contractBasePathAndPathsMatchService() throws Exception {
        Path contractPath = Path.of("..", "docs", "egov-user-contract.yml").normalize();
        assertTrue(Files.isRegularFile(contractPath), () -> "Missing contract at " + contractPath.toAbsolutePath());

        Map<String, Object> doc;
        try (InputStream in = Files.newInputStream(contractPath)) {
            doc = new Yaml().load(in);
        }

        assertEquals("/user", doc.get("basePath"), "basePath must match server.servlet.context-path=/user");

        @SuppressWarnings("unchecked")
        Map<String, Object> paths = (Map<String, Object>) doc.get("paths");
        assertNotNull(paths);

        for (String required : REQUIRED_PATHS) {
            assertTrue(paths.containsKey(required), "Contract missing path: " + required);
        }
    }
}