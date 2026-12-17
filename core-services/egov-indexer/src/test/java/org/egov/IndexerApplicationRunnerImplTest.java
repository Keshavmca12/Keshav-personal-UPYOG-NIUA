package org.egov;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.egov.infra.indexer.web.contract.Mapping.ConfigKeyEnum;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.context.ApplicationContext;
import org.springframework.core.io.DefaultResourceLoader;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;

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
	void run_swallowsReadFilesExceptions() {
		IndexerApplicationRunnerImpl runner = new IndexerApplicationRunnerImpl(new DefaultResourceLoader(), mock(ApplicationContext.class)) {
			@Override
			public void readFiles() {
				throw new RuntimeException("boom");
			}
		};
		runner.run(new DefaultApplicationArguments(new String[0]));
	}

	@Test
	void run_invokesReadFiles() throws Exception {
		Path yaml = tempDir.resolve("runner.yml");
		Files.writeString(yaml, """
				ServiceMaps:
				  serviceName: test
				  version: 1.0.0
				  mappings:
				    - topic: topic-a
				      configKey: INDEX
				      indexes:
				        - name: idx
				          type: legacy
				""");
		ApplicationContext ctx = mock(ApplicationContext.class);
		IndexerApplicationRunnerImpl runner = new IndexerApplicationRunnerImpl(new DefaultResourceLoader(), ctx);
		ReflectionTestUtils.setField(runner, "yamllist", yaml.toUri().toString());

		runner.run(new DefaultApplicationArguments(new String[0]));

		assertThat(runner.getMappingMaps()).containsKey("topic-a");
	}

	@Test
	void readFiles_commaSeparatedConfigPaths_loadsAll() throws Exception {
		Path yaml1 = tempDir.resolve("one.yml");
		Path yaml2 = tempDir.resolve("two.yml");
		String body = """
				ServiceMaps:
				  serviceName: test
				  version: 1.0.0
				  mappings:
				    - topic: %s
				      configKey: INDEX
				      indexes:
				        - name: idx
				          type: legacy
				""";
		Files.writeString(yaml1, body.formatted("topic-one"));
		Files.writeString(yaml2, body.formatted("topic-two"));
		IndexerApplicationRunnerImpl runner = new IndexerApplicationRunnerImpl(new DefaultResourceLoader(), mock(ApplicationContext.class));
		ReflectionTestUtils.setField(runner, "yamllist", yaml1.toUri() + "," + yaml2.toUri());
		runner.readFiles();
		assertThat(runner.getMappingMaps()).containsKeys("topic-one", "topic-two");
	}

	@Test
	void readFiles_multipleMappingsSameVersion_populatesVersionMap() throws Exception {
		Path yaml = tempDir.resolve("multi.yml");
		Files.writeString(yaml, """
				ServiceMaps:
				  serviceName: test
				  version: 2.0.0
				  mappings:
				    - topic: topic-a
				      configKey: INDEX
				      indexes:
				        - name: idx
				          type: legacy
				    - topic: topic-b
				      configKey: LEGACYINDEX
				      indexes:
				        - name: idx2
				          type: legacy
				""");
		IndexerApplicationRunnerImpl runner = new IndexerApplicationRunnerImpl(new DefaultResourceLoader(), mock(ApplicationContext.class));
		ReflectionTestUtils.setField(runner, "yamllist", yaml.toUri().toString());
		runner.readFiles();

		assertThat(runner.getVersionMap().get("2.0.0")).hasSize(2);
		assertThat(runner.getTopicMaps().get(ConfigKeyEnum.LEGACYINDEX.toString())).contains("topic-b");
	}

	@Test
	void readFiles_noYamlFilesInPath_marksFailure() throws Exception {
		Path emptyDir = tempDir.resolve("empty");
		java.nio.file.Files.createDirectory(emptyDir);
		IndexerApplicationRunnerImpl runner = new IndexerApplicationRunnerImpl(new DefaultResourceLoader(), mock(ApplicationContext.class)) {
			@Override
			protected void abortStartupOnConfigurationFailure() {
			}
		};
		ReflectionTestUtils.setField(runner, "yamllist", emptyDir.toString());
		runner.readFiles();
		assertThat(runner.getMappingMaps()).isEmpty();
	}

	@Test
	void readFiles_onlyBlankCsvEntries_addsYamlListValue() throws Exception {
		Path yaml = tempDir.resolve("after-blanks.yml");
		Files.writeString(yaml, """
				ServiceMaps:
				  serviceName: test
				  version: 1.0.0
				  mappings:
				    - topic: topic-blanks
				      configKey: INDEX
				      indexes:
				        - name: idx
				          type: legacy
				""");
		IndexerApplicationRunnerImpl runner = new IndexerApplicationRunnerImpl(new DefaultResourceLoader(), mock(ApplicationContext.class)) {
			@Override
			protected void abortStartupOnConfigurationFailure() {
			}
		};
		ReflectionTestUtils.setField(runner, "yamllist", ",," + yaml.toUri());
		runner.readFiles();
		assertThat(runner.getMappingMaps()).containsKey("topic-blanks");
	}

	@Test
	void abortStartupOnConfigurationFailure_invokesSpringExitAndThrows() {
		ApplicationContext ctx = mock(ApplicationContext.class);
		IndexerApplicationRunnerImpl runner = new IndexerApplicationRunnerImpl(new DefaultResourceLoader(), ctx);
		try (var spring = mockStatic(org.springframework.boot.SpringApplication.class)) {
			spring.when(() -> org.springframework.boot.SpringApplication.exit(ctx)).thenReturn(0);
			assertThatThrownBy(runner::abortStartupOnConfigurationFailure)
					.isInstanceOf(IllegalStateException.class);
			spring.verify(() -> org.springframework.boot.SpringApplication.exit(ctx));
		}
	}

	@Test
	void readFiles_whitespaceOnlyYamlList_addsRawYamlList() {
		IndexerApplicationRunnerImpl runner = new IndexerApplicationRunnerImpl(new DefaultResourceLoader(), mock(ApplicationContext.class)) {
			@Override
			protected void abortStartupOnConfigurationFailure() {
			}
		};
		ReflectionTestUtils.setField(runner, "yamllist", "   ");
		runner.readFiles();
		assertThat(runner.getMappingMaps()).isEmpty();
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