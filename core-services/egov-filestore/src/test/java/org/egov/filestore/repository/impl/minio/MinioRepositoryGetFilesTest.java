package org.egov.filestore.repository.impl.minio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;

import org.egov.filestore.config.FileStoreConfig;
import org.egov.filestore.persistence.entity.Artifact;
import org.egov.filestore.repository.impl.CloudFileMgrUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import io.minio.MinioClient;

class MinioRepositoryGetFilesTest {

	private MinioRepository repository;
	private MinioClient minioClient;
	private CloudFileMgrUtils util;

	@BeforeEach
	void setUp() throws Exception {
		minioClient = mock(MinioClient.class);
		MinioConfig config = mock(MinioConfig.class);
		when(config.getBucketName()).thenReturn("bucket");
		FileStoreConfig fileStoreConfig = mock(FileStoreConfig.class);
		when(fileStoreConfig.getPreSignedUrlTimeOut()).thenReturn(3600);
		when(fileStoreConfig.getImageLarge()).thenReturn("_large");
		when(fileStoreConfig.getImageMedium()).thenReturn("_medium");
		when(fileStoreConfig.getImageSmall()).thenReturn("_small");
		util = mock(CloudFileMgrUtils.class);
		repository = new MinioRepository(minioClient, config, util, fileStoreConfig);
		when(minioClient.getPresignedObjectUrl(any())).thenReturn("http://signed");
	}

	@Test
	void getFilesReturnsSignedUrlForPlainFile() {
		Artifact artifact = Artifact.builder().fileStoreId("id").fileName("bucket/doc.pdf").build();
		when(util.isFileAnImage("bucket/doc.pdf")).thenReturn(false);
		assertEquals("http://signed", repository.getFiles(List.of(artifact)).get("id"));
	}
}