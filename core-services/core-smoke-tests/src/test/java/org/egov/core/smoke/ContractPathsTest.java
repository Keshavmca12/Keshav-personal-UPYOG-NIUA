package org.egov.core.smoke;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Tag("unit")
class ContractPathsTest {

    @Test
    void resolve_prefersSiblingModuleWhenPresent(@TempDir Path dir) throws Exception {
        Path indexerDir = dir.resolve("egov-indexer/src/main/resources");
        Files.createDirectories(indexerDir);
        Path contract = indexerDir.resolve("egov-indexer-contract.yml");
        Files.writeString(contract, "openapi: 3.0.1\npaths: {}\n");
        Path moduleDir = dir.resolve("core-smoke-tests");
        Files.createDirectories(moduleDir);

        Path resolved = ContractPaths.resolveEgovIndexerContract(moduleDir);
        assertThat(resolved).isEqualTo(contract.normalize());
    }

    @Test
    void resolve_usesClasspathFixtureWhenSiblingMissing(@TempDir Path moduleDir) throws Exception {
        Files.createDirectories(moduleDir);
        Path resolved = ContractPaths.resolveEgovIndexerContract(moduleDir);
        assertThat(Files.exists(resolved)).isTrue();
        String content = Files.readString(resolved);
        assertThat(content).contains("index-operations");
    }

    @Test
    void materializeFixture_rejectsMissingResource() {
        assertThatThrownBy(() -> ContractPaths.materializeFixture(null, "/fixtures/does-not-exist.yml"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Missing contract fixture");
    }

    @Test
    void materializeFixture_wrapsIOException() {
        java.io.InputStream broken = new java.io.InputStream() {
            @Override
            public int read() throws java.io.IOException {
                throw new java.io.IOException("copy failed");
            }
        };
        assertThatThrownBy(() -> ContractPaths.materializeFixture(broken, "/fixtures/x"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Failed to load contract fixture");
    }
}