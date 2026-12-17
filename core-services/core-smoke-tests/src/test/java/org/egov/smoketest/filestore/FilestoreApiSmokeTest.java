package org.egov.smoketest.filestore;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.yaml.snakeyaml.Yaml;

class FilestoreApiSmokeTest {

	@Test
	void contractDefinesCorePaths() throws Exception {
		Path contract = Path.of("../docs/filestore-service-contract.yml");
		assertThat(Files.exists(contract)).isTrue();
		Map<String, Object> doc = new Yaml().load(Files.readString(contract));
		@SuppressWarnings("unchecked")
		Map<String, Object> paths = (Map<String, Object>) doc.get("paths");
		assertThat(paths.keySet()).contains("/files", "/files/id", "/files/url", "/files/tag", "/files/metadata");
		@SuppressWarnings("unchecked")
		Map<String, Object> filesPost = (Map<String, Object>) paths.get("/files");
		assertThat(filesPost).containsKey("post");
	}
}