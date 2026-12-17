package org.egov.filestore.persistence.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.egov.common.contract.request.RequestInfo;
import org.egov.common.contract.request.User;
import org.egov.filestore.domain.model.Artifact;
import org.egov.filestore.domain.model.FileLocation;
import org.egov.filestore.repository.CloudFilesManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;

class ArtifactRepositorySaveTest {

	private FileStoreJpaRepository jpaRepository;
	private CloudFilesManager cloudFilesManager;
	private ArtifactRepository repository;

	@BeforeEach
	void setUp() {
		jpaRepository = mock(FileStoreJpaRepository.class);
		cloudFilesManager = mock(CloudFilesManager.class);
		repository = new ArtifactRepository(jpaRepository, cloudFilesManager);
		ReflectionTestUtils.setField(repository, "isAzureStorageEnabled", false);
		ReflectionTestUtils.setField(repository, "azureBlobSource", "AzureBlobStorage");
	}

	@Test
	void savePersistsMappedEntities() {
		MockMultipartFile file = new MockMultipartFile("f", "a.txt", "text/plain", "x".getBytes());
		Artifact domain = Artifact.builder().multipartFile(file).fileContentInString("x")
				.fileLocation(new FileLocation("fs1", "mod", "tag", "tenant", "path/a.txt", "minio")).build();
		org.egov.filestore.persistence.entity.Artifact entity = org.egov.filestore.persistence.entity.Artifact.builder()
				.fileStoreId("fs1").build();
		when(jpaRepository.saveAll(any())).thenReturn(List.of(entity));

		RequestInfo requestInfo = new RequestInfo();
		User user = new User();
		user.setUuid("user-1");
		requestInfo.setUserInfo(user);

		List<String> ids = repository.save(List.of(domain), requestInfo);
		assertEquals(List.of("fs1"), ids);
		verify(cloudFilesManager).saveFiles(List.of(domain));
	}
}