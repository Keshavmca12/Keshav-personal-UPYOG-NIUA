package org.egov;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.context.ApplicationContext;
import org.springframework.core.io.DefaultResourceLoader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

class IndexerApplicationRunnerImplTest {

	@TempDir
	Path tempDir;

	@Test
	void resolveAllConfigFolders_splitsFilesAndDirectories() throws Exception {
		Path yaml = tempDir.resolve("child.yml");
		Files.writeString(yaml, "ServiceMaps:\n  serviceName: x\n  version: 1.0.0\n  mappings: []\n");
		Path txt = tempDir.resolve("ignore.txt");
		Files.writeString(txt, "x");

		ApplicationContext ctx = mock(ApplicationContext.class);
		IndexerApplicationRunnerImpl runner = new IndexerApplicationRunnerImpl(new DefaultResourceLoader(), ctx);

		List<String> resolved = runner.resolveAllConfigFolders(
				List.of(yaml.toUri().toString(), tempDir.toString()), "yml,yaml");

		assertThat(resolved).anyMatch(s -> s.endsWith("child.yml"));
	}

	@Test
	void getFilesInFolder_missingFolderThrows() {
		IndexerApplicationRunnerImpl runner = new IndexerApplicationRunnerImpl(new DefaultResourceLoader(), mock(ApplicationContext.class));
		assertThatThrownBy(() -> runner.getFilesInFolder("/path/does-not-exist", List.of("yml")))
				.isInstanceOf(RuntimeException.class);
	}

	@Test
	void readFiles_invalidYamlRecordsFailureWithoutProcessExit() throws Exception {
		Path yaml = tempDir.resolve("broken.yml");
		Files.writeString(yaml, "::::not-yaml");

		IndexerApplicationRunnerImpl runner = new IndexerApplicationRunnerImpl(new DefaultResourceLoader(), mock(ApplicationContext.class)) {
			@Override
			protected void abortStartupOnConfigurationFailure() {
				// prevent System.exit during unit tests
			}
		};
		org.springframework.test.util.ReflectionTestUtils.setField(runner, "yamllist", yaml.toUri().toString());
		runner.readFiles();
		assertThat(runner.getMappingMaps()).isEmpty();
	}

}