package org.egov.core.smoke;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Resolves OpenAPI contract files for offline smoke alignment checks.
 */
public final class ContractPaths {

    private ContractPaths() {
    }

    /**
     * Prefers the sibling {@code egov-indexer} module contract when present (merged tree),
     * otherwise falls back to the bundled classpath fixture under {@code /fixtures/}.
     */
    public static Path resolveEgovIndexerContract(Path moduleDirectory) {
        Path sibling = moduleDirectory.resolve("../egov-indexer/src/main/resources/egov-indexer-contract.yml").normalize();
        if (Files.exists(sibling)) {
            return sibling;
        }
        return materializeFixture(ContractPaths.class.getResourceAsStream("/fixtures/egov-indexer-contract.yml"),
                "/fixtures/egov-indexer-contract.yml");
    }

    static Path materializeFixture(java.io.InputStream in, String resource) {
        try {
            if (in == null) {
                throw new IllegalStateException("Missing contract fixture: " + resource);
            }
            Path fixture = Files.createTempFile("egov-indexer-contract", ".yml");
            fixture.toFile().deleteOnExit();
            Files.copy(in, fixture, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            return fixture;
        } catch (IOException e) {
            throw new IllegalStateException("Failed to load contract fixture " + resource, e);
        }
    }
}