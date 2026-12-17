package org.egov.filestore.repository.impl;

import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.imageio.ImageIO;

import org.apache.commons.io.FilenameUtils;
import org.egov.filestore.config.FileStoreConfig;
import org.egov.filestore.domain.model.Artifact;
import org.egov.filestore.domain.model.FileLocation;
import org.egov.filestore.repository.AzureClientFacade;
import org.egov.filestore.repository.CloudFilesManager;
import org.egov.tracer.model.CustomException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

import com.microsoft.azure.storage.OperationContext;
import com.microsoft.azure.storage.blob.BlobContainerPublicAccessType;
import com.microsoft.azure.storage.blob.BlobRequestOptions;
import com.microsoft.azure.storage.blob.CloudBlobClient;
import com.microsoft.azure.storage.blob.CloudBlobContainer;
import com.microsoft.azure.storage.blob.CloudBlockBlob;
import com.microsoft.azure.storage.blob.ListBlobItem;

import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
@ConditionalOnProperty(value = "isAzureStorageEnabled", havingValue = "true")
public class AzureBlobStorageImpl implements CloudFilesManager {

	private CloudBlobClient azureBlobClient;

	private final AzureClientFacade azureFacade;
	private final CloudFileMgrUtils util;
	private final FileStoreConfig fileStoreConfig;

	@Value("${is.container.fixed}")
	private Boolean isContainerFixed;

	@Value("${fixed.container.name}")
	private String fixedContainerName;

	@Value("${azure.blob.host}")
	private String azureBlobStorageHost;

	@Value("${azure.accountName}")
	private String azureAccountName;

	@Value("${azure.accountKey}")
	private String azureAccountKey;

	public AzureBlobStorageImpl(AzureClientFacade azureFacade, CloudFileMgrUtils util, FileStoreConfig fileStoreConfig) {
		this.azureFacade = azureFacade;
		this.util = util;
		this.fileStoreConfig = fileStoreConfig;
	}

	private CloudBlobClient client() {
		if (null == azureBlobClient) {
			azureBlobClient = azureFacade.getAzureClient();
		}
		return azureBlobClient;
	}

	@Override
	public void saveFiles(List<Artifact> artifacts) {
		CloudBlobClient blobClient = client();
		artifacts.forEach(artifact -> {
			CloudBlobContainer container = null;
			String completeName = artifact.getFileLocation().getFileName();
			int index = completeName.indexOf('/');
			String containerName = completeName.substring(0, index);
			String fileNameWithPath = completeName.substring(index + 1);
			try {
				if (Boolean.TRUE.equals(isContainerFixed)) {
					container = blobClient.getContainerReference(fixedContainerName);
				} else {
					container = blobClient.getContainerReference(containerName);
				}
				container.createIfNotExists(BlobContainerPublicAccessType.CONTAINER, new BlobRequestOptions(),
						new OperationContext());

				Long contentLength = artifact.getMultipartFile().getSize();
				BufferedInputStream inputStream = new BufferedInputStream(artifact.getMultipartFile().getInputStream());

				if (artifact.getMultipartFile().getContentType().startsWith("image/")) {
					String extension = FilenameUtils.getExtension(artifact.getMultipartFile().getOriginalFilename());
					Map<String, BufferedImage> mapOfImagesAndPaths = artifact.getThumbnailImages();
					for (Map.Entry<String, BufferedImage> entry : mapOfImagesAndPaths.entrySet()) {
						upload(container, entry.getKey(), null, null, entry.getValue(), extension);
						entry.getValue().flush();
					}
				}
				upload(container, fileNameWithPath, inputStream, contentLength, null, null);

				for (ListBlobItem blobItem : container.listBlobs()) {
					log.info("URI of blob is: {}", blobItem.getStorageUri().getPrimaryUri());
				}
			} catch (Exception e) {
				log.error("Exception while creating the container: ", e);
			}

		});
	}

	/**
	 * Image derivatives are derived from the stored original path (see SONAR_EXCEPTIONS.md).
	 */
	public Map<String, String> getFiles(Map<String, String> mapOfIdAndFilePath) {
		CloudBlobClient blobClient = client();
		Map<String, String> mapOfIdAndSASUrls = new HashMap<>();
		mapOfIdAndFilePath.keySet().forEach(id -> {
			if (Boolean.TRUE.equals(util.isFileAnImage(mapOfIdAndFilePath.get(id)))) {
				mapOfIdAndSASUrls.put(id, buildImageUrlList(mapOfIdAndFilePath.get(id), blobClient));
			} else {
				mapOfIdAndSASUrls.put(id, getSasUrl(mapOfIdAndFilePath.get(id),
						util.generateSASToken(blobClient, mapOfIdAndFilePath.get(id))));
			}
		});
		return mapOfIdAndSASUrls;
	}

	private String buildImageUrlList(String path, CloudBlobClient blobClient) {
		StringBuilder url = new StringBuilder();
		String[] imageFormats = { fileStoreConfig.getImageLarge(), fileStoreConfig.getImageMedium(),
				fileStoreConfig.getImageSmall() };
		url.append(getSasUrl(path, util.generateSASToken(blobClient, path)));
		String replaceString = path.substring(path.lastIndexOf('.'));
		for (String format : Arrays.asList(imageFormats)) {
			url.append(",");
			String variantPath = path.replace(replaceString, format + replaceString);
			url.append(getSasUrl(variantPath, util.generateSASToken(blobClient, variantPath)));
		}
		return url.toString();
	}

	private String getSasUrl(String path, String sasToken) {
		String host = azureBlobStorageHost.replace("$accountName", azureAccountName);
		return host + "/" + path + "?" + sasToken;
	}

	public void upload(CloudBlobContainer container, String completePath, InputStream inputStream, Long contentLength,
			BufferedImage image, String extension) {
		try {
			if (null == inputStream && null != image) {
				ByteArrayOutputStream os = new ByteArrayOutputStream();
				ImageIO.write(image, extension, os);
				CloudBlockBlob blob = container.getBlockBlobReference(completePath);
				blob.upload(new ByteArrayInputStream(os.toByteArray()), 8L * 1024 * 1024);
			} else {
				CloudBlockBlob blob = container.getBlockBlobReference(completePath);
				blob.upload(inputStream, contentLength);
			}

		} catch (Exception e) {
			throw new CustomException("WG_WF_UPLOAD_ERROR", e.getMessage());
		}
	}

	@Override
	public Map<String, String> getFiles(List<org.egov.filestore.persistence.entity.Artifact> artifacts) {
		CloudBlobClient blobClient = client();
		Map<String, String> mapOfIdAndSASUrls = new HashMap<>();
		for (org.egov.filestore.persistence.entity.Artifact artifact : artifacts) {
			if (Boolean.TRUE.equals(util.isFileAnImage(artifact.getFileName()))) {
				mapOfIdAndSASUrls.put(artifact.getFileStoreId(), buildImageUrlList(artifact.getFileName(), blobClient));
			} else {
				mapOfIdAndSASUrls.put(artifact.getFileStoreId(), getSasUrl(artifact.getFileName(),
						util.generateSASToken(blobClient, artifact.getFileName())));
			}
		}
		return mapOfIdAndSASUrls;
	}

	public Resource read(FileLocation fileLocation) {
		CloudBlobContainer container = null;
		File f = new File(fileLocation.getFileStoreId());
		CloudBlobClient blobClient = client();
		if (fileLocation.getFileSource().equals("AzureBlobStorage")) {
			try {
				String fileName = fileLocation.getFileName().substring(fileLocation.getFileName().indexOf('/') + 1);
				int index = fileLocation.getFileName().indexOf('/');
				String containerName = fileLocation.getFileName().substring(0, index);
				if (Boolean.TRUE.equals(isContainerFixed)) {
					container = blobClient.getContainerReference(fixedContainerName);
				} else {
					container = blobClient.getContainerReference(containerName);
				}

				CloudBlockBlob blob = container.getBlockBlobReference(fileName);

				blob.download(new FileOutputStream(f.getName()));
			} catch (Exception e) {
				throw new CustomException("WG_WF_READ_ERROR", e.getMessage());
			}
			return new FileSystemResource(Paths.get(f.getPath()).toFile());
		}
		return null;
	}

}