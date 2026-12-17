package org.egov.filestore.domain.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;

import org.egov.filestore.config.FileStoreConfig;
import org.egov.filestore.persistence.entity.Artifact;
import org.egov.filestore.persistence.repository.ArtifactRepository;
import org.egov.filestore.repository.CloudFilesManager;
import org.egov.filestore.repository.impl.CloudFileMgrUtils;
import org.egov.filestore.repository.impl.minio.MinioConfig;
import org.egov.filestore.validator.StorageValidator;
import org.junit.jupiter.api.Test;

class StorageServiceUrlsTest {

	@Test
	void getUrlsDelegatesToCloudManager() {
		ArtifactRepository repo = mock(ArtifactRepository.class);
		CloudFilesManager cloudFilesManager = mock(CloudFilesManager.class);
		Artifact entity = Artifact.builder().fileStoreId("a").build();
		when(repo.getByTenantIdAndFileStoreIdList("t", List.of("a"))).thenReturn(List.of(entity));
		when(cloudFilesManager.getFiles(List.of(entity))).thenReturn(Map.of("a", "url"));
		StorageService service = new StorageService(repo, new IdGeneratorService(), mock(FileStoreConfig.class),
				mock(StorageValidator.class), mock(MinioConfig.class), mock(CloudFileMgrUtils.class), cloudFilesManager);
		assertEquals("url", service.getUrls("t", List.of("a")).get("a"));
	}
}