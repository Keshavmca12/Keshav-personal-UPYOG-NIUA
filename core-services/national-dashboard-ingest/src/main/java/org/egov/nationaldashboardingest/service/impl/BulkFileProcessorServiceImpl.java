package org.egov.nationaldashboardingest.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.egov.nationaldashboardingest.repository.BulkIngestJobRepository;
import org.egov.nationaldashboardingest.service.BatchIngestionProcessor;
import org.egov.nationaldashboardingest.service.BulkFileProcessorService;
import org.egov.nationaldashboardingest.utils.BulkIngestConstants;
import org.egov.nationaldashboardingest.utils.DelimitedStreamingBatchReader;
import org.egov.nationaldashboardingest.utils.ExcelStreamingBatchReader;
import org.egov.nationaldashboardingest.utils.S3FileDownloader;
import org.egov.nationaldashboardingest.web.models.BulkIngestInitDetail;
import org.egov.nationaldashboardingest.web.models.BulkIngestJob;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class BulkFileProcessorServiceImpl implements BulkFileProcessorService {

    private final S3FileDownloader s3FileDownloader;
    private final ExcelStreamingBatchReader excelStreamingBatchReader;
    private final DelimitedStreamingBatchReader delimitedStreamingBatchReader;
    private final BatchIngestionProcessor batchIngestionProcessor;
    private final BulkIngestJobRepository bulkIngestJobRepository;

    @Override
    public void processBulkFile(BulkIngestInitDetail bulkIngestInitDetail) {
        if (bulkIngestInitDetail == null || bulkIngestInitDetail.getFileName() == null) {
            log.error("Invalid bulk ingest init detail provided for processing");
            return;
        }

        String fileName = bulkIngestInitDetail.getFileName();
        String stateCode = bulkIngestInitDetail.getStateCode();

        Optional<BulkIngestJob> existingJobOpt = bulkIngestJobRepository.findByFileName(fileName);
        if (shouldSkipExistingJob(existingJobOpt, fileName)) {
            return;
        }

        String jobId = existingJobOpt.map(BulkIngestJob::getId).orElse(UUID.randomUUID().toString());
        registerJobInProgress(jobId, fileName, stateCode, existingJobOpt);

        File tempFile = null;
        List<Map<String, Object>> failedDatesList = new ArrayList<>();
        int totalRowsProcessed = 0;

        try {
            tempFile = s3FileDownloader.downloadFileFromS3(fileName);
            if (tempFile == null) {
                log.error("Failed to download S3 file: {}. File object is null.", fileName);
                bulkIngestJobRepository.updateJobStatus(jobId, BulkIngestConstants.JOB_STATUS_FAILED, 0, 0,
                        System.currentTimeMillis());
                return;
            }

            totalRowsProcessed = streamAndIngestRows(bulkIngestInitDetail, tempFile, failedDatesList);
            log.info("Finished processing bulk file: {}. Total rows processed: {}, Failures: {}",
                    fileName, totalRowsProcessed, failedDatesList.size());
            bulkIngestJobRepository.updateJobStatus(jobId, BulkIngestConstants.JOB_STATUS_COMPLETED,
                    totalRowsProcessed, failedDatesList.size(), System.currentTimeMillis());

        } catch (Exception e) {
            log.error("Error processing bulk ingest init file: {}", fileName, e);
            bulkIngestJobRepository.updateJobStatus(jobId, BulkIngestConstants.JOB_STATUS_FAILED, 0, 0,
                    System.currentTimeMillis());
        } finally {
            deleteTempFile(tempFile);
        }
    }

    private boolean shouldSkipExistingJob(Optional<BulkIngestJob> existingJobOpt, String fileName) {
        if (existingJobOpt.isEmpty()) {
            return false;
        }
        BulkIngestJob existingJob = existingJobOpt.get();
        if (BulkIngestConstants.JOB_STATUS_COMPLETED.equalsIgnoreCase(existingJob.getStatus())) {
            log.warn(
                    "Bulk file [{}] has already been successfully processed (processedRows={}, failedRows={}). Skipping execution for idempotency.",
                    fileName, existingJob.getTotalRowsProcessed(), existingJob.getFailedRowsCount());
            return true;
        }
        if (BulkIngestConstants.JOB_STATUS_IN_PROGRESS.equalsIgnoreCase(existingJob.getStatus())) {
            log.warn("Bulk file [{}] is currently being processed by another worker task. Skipping duplicate execution.",
                    fileName);
            return true;
        }
        return false;
    }

    private void registerJobInProgress(String jobId, String fileName, String stateCode,
            Optional<BulkIngestJob> existingJobOpt) {
        long now = System.currentTimeMillis();
        BulkIngestJob job = BulkIngestJob.builder()
                .id(jobId)
                .fileName(fileName)
                .stateCode(stateCode != null ? stateCode : "UNKNOWN")
                .status(BulkIngestConstants.JOB_STATUS_IN_PROGRESS)
                .createdTime(existingJobOpt.map(BulkIngestJob::getCreatedTime).orElse(now))
                .lastModifiedTime(now)
                .build();
        bulkIngestJobRepository.save(job);
    }

    private int streamAndIngestRows(BulkIngestInitDetail bulkIngestInitDetail, File tempFile,
            List<Map<String, Object>> failedDatesList) {
        String fileName = bulkIngestInitDetail.getFileName();
        if (isDelimitedTextFile(bulkIngestInitDetail)) {
            log.info("Processing bulk dataset [{}] using DelimitedStreamingBatchReader", fileName);
            return delimitedStreamingBatchReader.processDelimitedFileInBatches(tempFile,
                    bulkIngestInitDetail.getDelimiter(),
                    batchDataList -> batchIngestionProcessor.processBatchWithFallback(batchDataList, null,
                            failedDatesList));
        }
        log.info("Processing bulk dataset [{}] using ExcelStreamingBatchReader", fileName);
        return excelStreamingBatchReader.processExcelFileInBatches(tempFile,
                batchDataList -> batchIngestionProcessor.processBatchWithFallback(batchDataList, null,
                        failedDatesList));
    }

    private static boolean isDelimitedTextFile(BulkIngestInitDetail bulkIngestInitDetail) {
        String lowerName = bulkIngestInitDetail.getFileName().toLowerCase();
        return lowerName.endsWith(".csv") || lowerName.endsWith(".psv")
                || lowerName.endsWith(".txt") || lowerName.endsWith(".tsv")
                || "CSV".equalsIgnoreCase(bulkIngestInitDetail.getFileType())
                || "PSV".equalsIgnoreCase(bulkIngestInitDetail.getFileType())
                || "TEXT".equalsIgnoreCase(bulkIngestInitDetail.getFileType());
    }

    private static void deleteTempFile(File tempFile) {
        if (tempFile == null || !tempFile.exists()) {
            return;
        }
        try {
            boolean deleted = Files.deleteIfExists(tempFile.toPath());
            log.info("Temporary file deleted from /tmp: {}, status: {}", tempFile.getAbsolutePath(), deleted);
        } catch (IOException e) {
            log.warn("Failed to delete temporary file: {}", tempFile.getAbsolutePath(), e);
        }
    }
}