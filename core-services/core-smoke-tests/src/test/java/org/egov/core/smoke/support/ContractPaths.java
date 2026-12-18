package org.egov.core.smoke.support;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Resolves service OpenAPI/Swagger contract files relative to the core-services tree.
 */
public final class ContractPaths {

    private ContractPaths() {
    }

    public static Path resolveEgovUserContract(Path smokeModuleDir) {
        Path sibling = smokeModuleDir.getParent().resolve("egov-user/src/main/resources/egov-user-contract.yml");
        if (Files.isRegularFile(sibling)) {
            return sibling.normalize();
        }
        Path docs = smokeModuleDir.getParent().resolve("docs/egov-user-contract.yml");
        if (Files.isRegularFile(docs)) {
            return docs.normalize();
        }
        throw new IllegalStateException("egov-user contract not found from " + smokeModuleDir);
    }

    public static String read(Path contract) throws IOException {
        return Files.readString(contract);
    }

    public static InputStream classpathResource(String resource) {
        InputStream in = ContractPaths.class.getResourceAsStream(resource);
        if (in == null) {
            throw new IllegalStateException("Missing classpath resource " + resource);
        }
        return in;
    }
}