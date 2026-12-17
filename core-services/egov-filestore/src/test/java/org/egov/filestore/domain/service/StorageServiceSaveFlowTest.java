package org.egov.filestore.domain.service;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.egov.common.contract.request.RequestInfo;
import org.egov.filestore.config.FileStoreConfig;
import org.egov.filestore.persistence.repository.ArtifactRepository;
import org.egov.filestore.repository.CloudFilesManager;
import org.egov.filestore.repository.impl.CloudFileMgrUtils;
import org.egov.filestore.repository.impl.minio.MinioConfig;
import org.egov.filestore.validator.StorageValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;

class StorageServiceSaveFlowTest {

	private ArtifactRepository artifactRepository;
	private StorageService storageService;

	@BeforeEach
	void setUp() {
		artifactRepository = mock(ArtifactRepository.class);
		FileStoreConfig fileStoreConfig = mock(FileStoreConfig.class);
		when(fileStoreConfig.getImageCharsetType()).thenReturn("ISO-8859-1");
		when(fileStoreConfig.getImageFormats()).thenReturn(List.of("png"));
		MinioConfig minioConfig = mock(MinioConfig.class);
		when(minioConfig.getBucketName()).thenReturn("bucket");
		StorageValidator validator = mock(StorageValidator.class);
		storageService = new StorageService(artifactRepository, new IdGeneratorService(), fileStoreConfig, validator,
				minioConfig, mock(CloudFileMgrUtils.class), mock(CloudFilesManager.class));
		ReflectionTestUtils.setField(storageService, "filenameLength", 5);
		ReflectionTestUtils.setField(storageService, "useLetters", true);
		ReflectionTestUtils.setField(storageService, "useNumbers", false);
		when(artifactRepository.save(anyList(), any())).thenReturn(List.of("id-1"));
	}

	@Test
	void saveDelegatesToRepository() {
		MockMultipartFile file = new MockMultipartFile("file", "hello.txt", "text/plain", "hello".getBytes());
		storageService.save(List.of(file), "module", "tag", "tenant", new RequestInfo());
		verify(artifactRepository).save(anyList(), any(RequestInfo.class));
	}
}