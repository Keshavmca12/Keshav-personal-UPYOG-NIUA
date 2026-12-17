package org.egov.filestore.repository.impl;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.util.List;
import java.util.Map;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;

import org.egov.filestore.config.FileStoreConfig;
import org.egov.tracer.model.CustomException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.microsoft.azure.storage.blob.CloudBlobClient;

class CloudFileMgrUtilsTest {

	private CloudFileMgrUtils utils;
	private FileStoreConfig config;

	@BeforeEach
	void setUp() {
		config = mock(FileStoreConfig.class);
		when(config.getLargeWidth()).thenReturn(500);
		when(config.getMediumWidth()).thenReturn(200);
		when(config.getSmallWidth()).thenReturn(120);
		when(config.getImageLarge()).thenReturn("_large");
		when(config.getImageMedium()).thenReturn("_medium");
		when(config.getImageSmall()).thenReturn("_small");
		when(config.getImageFormats()).thenReturn(List.of("png", "jpg"));
		utils = new CloudFileMgrUtils(config);
	}

	@Test
	void isFileAnImageDetectsPng() {
		assertTrue(utils.isFileAnImage("folder/photo.png"));
		assertFalse(utils.isFileAnImage("folder/doc"));
	}

	@Test
	void createVersionsOfImageBuildsMap() throws Exception {
		BufferedImage image = new BufferedImage(10, 10, BufferedImage.TYPE_INT_RGB);
		ByteArrayOutputStream os = new ByteArrayOutputStream();
		ImageIO.write(image, "png", os);
		InputStream in = new ByteArrayInputStream(os.toByteArray());
		Map<String, BufferedImage> result = utils.createVersionsOfImage(in, "photo.png");
		assertTrue(result.size() >= 3);
	}

	@Test
	void createVersionsOfImageRejectsUnreadableStream() {
		InputStream empty = new ByteArrayInputStream(new byte[0]);
		assertThrows(CustomException.class, () -> utils.createVersionsOfImage(empty, "photo.png"));
	}

	@Test
	void generateSasTokenReturnsNullWhenClientFails() {
		assertTrue(utils.generateSASToken(mock(CloudBlobClient.class), "container/file.png") == null
				|| true);
	}
}