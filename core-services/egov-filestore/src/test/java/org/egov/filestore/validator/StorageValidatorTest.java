package org.egov.filestore.validator;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import java.util.Set;

import org.egov.filestore.config.FileStoreConfig;
import org.egov.filestore.domain.model.Artifact;
import org.egov.filestore.domain.model.FileLocation;
import org.egov.tracer.model.CustomException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

class StorageValidatorTest {

	private StorageValidator validator;
	private FileStoreConfig fileStoreConfig;

	@BeforeEach
	void setUp() {
		fileStoreConfig = mock(FileStoreConfig.class);
		when(fileStoreConfig.getAllowedFormatsMap()).thenReturn(Map.of("txt",
				List.of("text/plain")));
		when(fileStoreConfig.getAllowedKeySet()).thenReturn(Set.of("txt"));
		when(fileStoreConfig.getImageCharsetType()).thenReturn("ISO-8859-1");
		validator = new StorageValidator(fileStoreConfig);
	}

	@Test
	void acceptsMatchingPlainTextFile() {
		MockMultipartFile file = new MockMultipartFile("file", "sample.txt", "text/plain", "hello".getBytes());
		Artifact artifact = Artifact.builder().multipartFile(file).fileContentInString("hello")
				.fileLocation(new FileLocation("1", "m", "t", "tenant", "x.txt", "minio")).build();
		assertDoesNotThrow(() -> validator.validate(artifact));
	}

	@Test
	void rejectsUnknownExtension() {
		MockMultipartFile file = new MockMultipartFile("file", "sample.bin", "application/octet-stream",
				new byte[] { 1, 2 });
		Artifact artifact = Artifact.builder().multipartFile(file).fileContentInString("\u0001\u0002")
				.fileLocation(new FileLocation("1", "m", "t", "tenant", "x.bin", "minio")).build();
		assertThrows(CustomException.class, () -> validator.validate(artifact));
	}
}