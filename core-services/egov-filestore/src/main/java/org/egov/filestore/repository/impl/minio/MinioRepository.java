package org.egov.filestore.repository.impl.minio;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.imageio.ImageIO;

import org.apache.commons.io.FilenameUtils;
import org.egov.filestore.config.FileStoreConfig;
import org.egov.filestore.domain.model.FileLocation;
import org.egov.filestore.persistence.entity.Artifact;
import org.egov.filestore.repository.CloudFilesManager;
import org.egov.filestore.repository.impl.CloudFileMgrUtils;
import org.egov.tracer.model.CustomException;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import io.minio.GetObjectArgs;
import io.minio.GetPresignedObjectUrlArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.errors.ErrorResponseException;
import io.minio.errors.InsufficientDataException;
import io.minio.errors.InternalException;
import io.minio.errors.InvalidBucketNameException;
import io.minio.errors.InvalidExpiresRangeException;
import io.minio.errors.InvalidResponseException;
import io.minio.errors.MinioException;
import io.minio.errors.ServerException;
import io.minio.errors.XmlParserException;
import io.minio.http.Method;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@ConditionalOnProperty(value = "isS3Enabled", havingValue = "true")
public class MinioRepository implements CloudFilesManager {

	private static final String ERROR_IN_CONFIGURATION = "Error in Configuration";

	private final MinioClient minioClient;
	private final MinioConfig minioConfig;
	private final CloudFileMgrUtils util;
	private final FileStoreConfig fileStoreConfig;

	public MinioRepository(MinioClient minioClient, MinioConfig minioConfig, CloudFileMgrUtils util,
			FileStoreConfig fileStoreConfig) {
		this.minioClient = minioClient;
		this.minioConfig = minioConfig;
		this.util = util;
		this.fileStoreConfig = fileStoreConfig;
	}

	@Override
	public void saveFiles(List<org.egov.filestore.domain.model.Artifact> artifacts) {
		artifacts.forEach(artifact -> {
			FileLocation fileLocation = artifact.getFileLocation();
			String completeName = fileLocation.getFileName();
			int index = completeName.indexOf('/');
			String fileNameWithPath = completeName.substring(index + 1);
			push(artifact.getMultipartFile(), fileNameWithPath);

			if (artifact.getThumbnailImages() != null && !artifact.getThumbnailImages().isEmpty()) {
				pushThumbnailImages(artifact);
			}

			fileLocation.setFileSource(minioConfig.getSource());
		});
	}

	private void push(MultipartFile multipartFile, String fileNameWithPath) {
		try (InputStream is = multipartFile.getInputStream()) {
			long streamSize = multipartFile.getSize() > 0 ? multipartFile.getSize() : is.available();
			PutObjectArgs putObjectArgs = PutObjectArgs.builder().bucket(minioConfig.getBucketName())
					.object(fileNameWithPath).stream(is, streamSize, -1)
					.contentType(multipartFile.getContentType()).build();
			minioClient.putObject(putObjectArgs);
			log.debug("Upload Successful");
		} catch (MinioException | InvalidKeyException | IllegalArgumentException | NoSuchAlgorithmException
				| IOException e) {
			log.error("Error occurred: ", e);
			throw new CustomException("MINIO_UPLOAD_ERROR", ERROR_IN_CONFIGURATION);
		}
	}

	private void push(InputStream is, String contentType, String fileNameWithPath) {
		try {
			long streamSize = is.available();
			PutObjectArgs putObjectArgs = PutObjectArgs.builder().bucket(minioConfig.getBucketName())
					.object(fileNameWithPath).stream(is, streamSize, -1).contentType(contentType).build();
			minioClient.putObject(putObjectArgs);
		} catch (MinioException | InvalidKeyException | IllegalArgumentException | NoSuchAlgorithmException
				| IOException e) {
			log.error("Error occurred: {}", e.getMessage());
			throw new CustomException("MINIO_UPLOAD_ERROR", ERROR_IN_CONFIGURATION);
		}
	}

	private void pushThumbnailImages(org.egov.filestore.domain.model.Artifact artifact) {
		try {
			for (Map.Entry<String, BufferedImage> entry : artifact.getThumbnailImages().entrySet()) {
				ByteArrayOutputStream os = new ByteArrayOutputStream();
				ImageIO.write(entry.getValue(),
						FilenameUtils.getExtension(artifact.getMultipartFile().getOriginalFilename()), os);
				byte[] byteArray = os.toByteArray();
				try (ByteArrayInputStream inputStream = new ByteArrayInputStream(byteArray)) {
					push(inputStream, artifact.getMultipartFile().getContentType(), entry.getKey());
				}
				os.flush();
			}
		} catch (Exception ioe) {
			log.error("Exception while uploading the image: ", ioe);
			Map<String, String> map = new HashMap<>();
			map.put("ERROR_MINIO_UPLOAD", "An error has occured while trying to upload image to filestore system .");
			throw new CustomException(map);
		}
	}

	@Override
	public Map<String, String> getFiles(List<Artifact> artifacts) {
		Map<String, String> mapOfIdAndSasUrls = new HashMap<>();
		for (Artifact artifact : artifacts) {
			String fileLocation = artifact.getFileLocation().getFileName();
			String fileName = fileLocation.substring(fileLocation.indexOf('/') + 1);
			String signedUrl = getSignedUrl(fileName);
			if (Boolean.TRUE.equals(util.isFileAnImage(artifact.getFileName()))) {
				try {
					signedUrl = appendThumbnailSignedUrls(fileName, new StringBuilder(signedUrl));
				} catch (InvalidKeyException | ErrorResponseException | IllegalArgumentException
						| InsufficientDataException | InternalException | InvalidBucketNameException
						| InvalidExpiresRangeException | InvalidResponseException | NoSuchAlgorithmException
						| XmlParserException | IOException e) {
					log.warn("Failed to append thumbnail signed URLs for {}", fileName, e);
				}
			}
			mapOfIdAndSasUrls.put(artifact.getFileStoreId(), signedUrl);
		}
		return mapOfIdAndSasUrls;
	}

	private String appendThumbnailSignedUrls(String fileName, StringBuilder url)
			throws InvalidKeyException, ErrorResponseException, IllegalArgumentException, InsufficientDataException,
			InternalException, InvalidBucketNameException, InvalidExpiresRangeException, InvalidResponseException,
			NoSuchAlgorithmException, XmlParserException, IOException {
		String[] imageFormats = { fileStoreConfig.getImageLarge(), fileStoreConfig.getImageMedium(),
				fileStoreConfig.getImageSmall() };
		for (String format : Arrays.asList(imageFormats)) {
			url.append(",");
			String replaceString = fileName.substring(fileName.lastIndexOf('.'));
			String path = fileName.replace(replaceString, format + replaceString);
			url.append(getSignedUrl(path));
		}
		return url.toString();
	}

	private String getSignedUrl(String fileName) {
		try {
			return minioClient.getPresignedObjectUrl(GetPresignedObjectUrlArgs.builder().method(Method.GET)
					.bucket(minioConfig.getBucketName()).object(fileName)
					.expiry(fileStoreConfig.getPreSignedUrlTimeOut()).build());
		} catch (InvalidKeyException | ErrorResponseException | IllegalArgumentException | InsufficientDataException
				| InternalException | InvalidBucketNameException | InvalidExpiresRangeException
				| InvalidResponseException | NoSuchAlgorithmException | XmlParserException | ServerException
				| IOException e) {
			log.error("Failed to generate presigned URL for {}", fileName, e);
			return null;
		}
	}

	public Resource read(FileLocation fileLocation) {
		File f = new File(fileLocation.getFileStoreId());
		if (fileLocation.getFileSource() == null || fileLocation.getFileSource().equals(minioConfig.getSource())) {
			String fileName = fileLocation.getFileName().substring(fileLocation.getFileName().indexOf('/') + 1);
			try (InputStream objectStream = minioClient
					.getObject(GetObjectArgs.builder().bucket(minioConfig.getBucketName()).object(fileName).build())) {
				Files.copy(objectStream, Paths.get(f.getName()), StandardCopyOption.REPLACE_EXISTING);
			} catch (InvalidKeyException | ErrorResponseException | IllegalArgumentException
					| InsufficientDataException | InternalException | InvalidBucketNameException
					| InvalidResponseException | NoSuchAlgorithmException | XmlParserException | IOException
					| ServerException e) {
				log.error("Error while downloading the file ", e);
				Map<String, String> map = new HashMap<>();
				map.put("ERROR_MINIO_DOWNLOAD",
						"An error has occured while trying to download image from filestore system .");
				throw new CustomException(map);
			}
			return new FileSystemResource(Paths.get(f.getPath()).toFile());
		}
		return null;
	}

}