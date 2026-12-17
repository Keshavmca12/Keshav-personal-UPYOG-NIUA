package org.egov.filestore.repository.impl;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;

import org.egov.filestore.config.FileStoreConfig;
import org.egov.filestore.persistence.entity.Artifact;
import org.egov.filestore.repository.AzureClientFacade;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AzureBlobStorageImplImageTest {

	private AzureBlobStorageImpl storage;
	private CloudFileMgrUtils util;
	private FileStoreConfig fileStoreConfig;

	@BeforeEach
	void setUp() {
		util = mock(CloudFileMgrUtils.class);
		fileStoreConfig = mock(FileStoreConfig.class);
		when(fileStoreConfig.getImageLarge()).thenReturn("_large");
		when(fileStoreConfig.getImageMedium()).thenReturn("_medium");
		when(fileStoreConfig.getImageSmall()).thenReturn("_small");
		storage = new AzureBlobStorageImpl(mock(AzureClientFacade.class), util, fileStoreConfig);
		org.springframework.test.util.ReflectionTestUtils.setField(storage, "azureBlobStorageHost",
				"https://acc.blob.core.windows.net");
		org.springframework.test.util.ReflectionTestUtils.setField(storage, "azureAccountName", "acc");
	}

	@Test
	void getFilesForImageIncludesVariantUrls() {
		Artifact artifact = Artifact.builder().fileStoreId("id").fileName("container/photo.png").build();
		when(util.isFileAnImage("container/photo.png")).thenReturn(true);
		when(util.generateSASToken(null, "container/photo.png")).thenReturn("t0");
		when(util.generateSASToken(null, "container/photo_large.png")).thenReturn("t1");
		when(util.generateSASToken(null, "container/photo_medium.png")).thenReturn("t2");
		when(util.generateSASToken(null, "container/photo_small.png")).thenReturn("t3");
		Map<String, String> urls = storage.getFiles(List.of(artifact));
		assertTrue(urls.get("id").contains(","));
	}
}