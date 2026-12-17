package org.egov.filestore.repository.impl;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.UnsupportedEncodingException;

import org.egov.filestore.config.FileStoreConfig;
import org.egov.filestore.repository.AzureClientFacade;
import org.egov.tracer.model.CustomException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AzureBlobStorageImplTest {

	private AzureBlobStorageImpl azureBlobStorageImpl;

	@BeforeEach
	void setUp() {
		azureBlobStorageImpl = new AzureBlobStorageImpl(mock(AzureClientFacade.class), mock(CloudFileMgrUtils.class),
				mock(FileStoreConfig.class));
	}

	@Test
	void uploadWithInputStreamThrowsCustomException() throws UnsupportedEncodingException {
		ByteArrayInputStream inputStream = new ByteArrayInputStream("AAAAAAAA".getBytes("UTF-8"));
		assertThrows(CustomException.class,
				() -> uploadWithInputStream(inputStream));
	}

	private void uploadWithInputStream(ByteArrayInputStream inputStream) {
		azureBlobStorageImpl.upload(null, "Complete Path", inputStream, 3L, new BufferedImage(1, 1, 1), "Extension");
	}

	@Test
	void uploadBufferedImageOnlyThrowsCustomException() {
		assertThrows(CustomException.class, this::uploadImageOnly);
	}

	private void uploadImageOnly() {
		azureBlobStorageImpl.upload(null, "Complete Path", null, 3L, new BufferedImage(1, 1, 1), "Extension");
	}

	@Test
	void uploadNullImageThrowsCustomException() {
		assertThrows(CustomException.class, this::uploadNullImage);
	}

	private void uploadNullImage() {
		azureBlobStorageImpl.upload(null, "Complete Path", null, 3L, null, "Extension");
	}
}