package org.egov.filestore.repository.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;

import org.egov.filestore.config.FileStoreConfig;
import org.egov.filestore.persistence.entity.Artifact;
import org.egov.filestore.repository.AzureClientFacade;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AzureBlobStorageImplMapTest {

	private AzureBlobStorageImpl storage;
	private CloudFileMgrUtils util;

	@BeforeEach
	void setUp() {
		util = mock(CloudFileMgrUtils.class);
		storage = new AzureBlobStorageImpl(mock(AzureClientFacade.class), util, mock(FileStoreConfig.class));
	}

	@Test
	void getFilesForNonImageReturnsSingleUrl() {
		Artifact artifact = Artifact.builder().fileStoreId("id1").fileName("container/doc.pdf").build();
		when(util.isFileAnImage("container/doc.pdf")).thenReturn(false);
		when(util.generateSASToken(null, "container/doc.pdf")).thenReturn("token");
		org.springframework.test.util.ReflectionTestUtils.setField(storage, "azureBlobStorageHost",
				"https://acc.blob.core.windows.net");
		org.springframework.test.util.ReflectionTestUtils.setField(storage, "azureAccountName", "acc");
		Map<String, String> result = storage.getFiles(List.of(artifact));
		assertEquals("https://acc.blob.core.windows.net/container/doc.pdf?token", result.get("id1"));
	}
}