package org.egov.filestore.persistence.repository;

import java.io.IOException;
import java.util.List;

import org.egov.common.contract.request.RequestInfo;
import org.egov.filestore.domain.model.FileInfo;
import org.egov.filestore.domain.model.FileLocation;
import org.egov.filestore.domain.model.Resource;
import org.egov.filestore.persistence.entity.Artifact;
import org.egov.filestore.repository.CloudFilesManager;
import org.egov.filestore.repository.impl.AzureBlobStorageImpl;
import org.egov.filestore.repository.impl.minio.MinioRepository;
import org.egov.tracer.model.CustomException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class ArtifactRepository {

	private final FileStoreJpaRepository fileStoreJpaRepository;
	private final CloudFilesManager cloudFilesManager;

	@Value("${isAzureStorageEnabled}")
	private Boolean isAzureStorageEnabled;

	@Value("${source.azure.blob}")
	private String azureBlobSource;

	public ArtifactRepository(FileStoreJpaRepository fileStoreJpaRepository, CloudFilesManager cloudFilesManager) {
		this.fileStoreJpaRepository = fileStoreJpaRepository;
		this.cloudFilesManager = cloudFilesManager;
	}

	public List<String> save(List<org.egov.filestore.domain.model.Artifact> artifacts, RequestInfo requestInfo) {
		cloudFilesManager.saveFiles(artifacts);
		List<Artifact> artifactEntities = artifacts.stream().map(artifact -> mapToEntity(artifact, requestInfo))
				.toList();
		return fileStoreJpaRepository.saveAll(artifactEntities).stream().map(Artifact::getFileStoreId).toList();
	}

	private Artifact mapToEntity(org.egov.filestore.domain.model.Artifact artifact, RequestInfo requestInfo) {

		FileLocation fileLocation = artifact.getFileLocation();
		Artifact entityArtifact = Artifact.builder().fileStoreId(fileLocation.getFileStoreId())
				.fileName(fileLocation.getFileName()).contentType(artifact.getMultipartFile().getContentType())
				.module(fileLocation.getModule()).tag(fileLocation.getTag()).tenantId(fileLocation.getTenantId())
				.fileSource(fileLocation.getFileSource()).build();
		if (Boolean.TRUE.equals(isAzureStorageEnabled)) {
			entityArtifact.setFileSource(azureBlobSource);
		}
		if (requestInfo != null && requestInfo.getUserInfo() != null) {
			entityArtifact.setCreatedBy(requestInfo.getUserInfo().getUuid());
			entityArtifact.setLastModifiedBy(requestInfo.getUserInfo().getUuid());
		}
		long now = System.currentTimeMillis();
		entityArtifact.setCreatedTime(now);
		entityArtifact.setLastModifiedTime(now);

		return entityArtifact;
	}

	public Resource find(String fileStoreId, String tenantId) throws IOException {
		Artifact artifact = fileStoreJpaRepository.findByFileStoreIdAndTenantId(fileStoreId, tenantId);
		if (artifact == null) {
			throw new CustomException("NOT_FOUND", "Invalid filestoreid or tenantid");
		}

		org.springframework.core.io.Resource storageResource = resolveStorageResource(artifact);
		if (storageResource != null) {
			return new Resource(artifact.getContentType(), artifact.getFileName(), storageResource,
					artifact.getTenantId(), storageResource.getFile().length() + " bytes");
		}
		return null;
	}

	private org.springframework.core.io.Resource resolveStorageResource(Artifact artifact) throws IOException {
		String fileSource = artifact.getFileLocation().getFileSource();
		if ("minio".equals(fileSource)) {
			MinioRepository repo = (MinioRepository) cloudFilesManager;
			return repo.read(artifact.getFileLocation());
		}
		if ("AzureBlobStorage".equals(fileSource)) {
			AzureBlobStorageImpl repo = (AzureBlobStorageImpl) cloudFilesManager;
			return repo.read(artifact.getFileLocation());
		}
		return null;
	}

	public List<FileInfo> findByTag(String tag, String tenantId) {
		return fileStoreJpaRepository.findByTagAndTenantId(tag, tenantId).stream().map(this::mapArtifactToFileInfo)
				.toList();
	}

	private FileInfo mapArtifactToFileInfo(Artifact artifact) {
		FileLocation fileLocation = new FileLocation(artifact.getFileStoreId(), artifact.getModule(), artifact.getTag(),
				artifact.getTenantId(), artifact.getFileName(), artifact.getFileSource());

		return new FileInfo(artifact.getContentType(), fileLocation, artifact.getTenantId());
	}

	public List<Artifact> getByTenantIdAndFileStoreIdList(String tenantId, List<String> fileStoreIds) {
		return fileStoreJpaRepository.findByTenantIdAndFileStoreIdList(tenantId, fileStoreIds);
	}
}