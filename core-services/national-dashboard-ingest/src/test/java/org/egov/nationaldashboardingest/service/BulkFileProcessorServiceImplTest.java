package org.egov.nationaldashboardingest.service;

import org.egov.nationaldashboardingest.repository.BulkIngestJobRepository;
import org.egov.nationaldashboardingest.service.impl.BulkFileProcessorServiceImpl;
import org.egov.nationaldashboardingest.utils.BulkIngestConstants;
import org.egov.nationaldashboardingest.utils.DelimitedStreamingBatchReader;
import org.egov.nationaldashboardingest.utils.ExcelStreamingBatchReader;
import org.egov.nationaldashboardingest.utils.S3FileDownloader;
import org.egov.nationaldashboardingest.web.models.BulkIngestInitDetail;
import org.egov.nationaldashboardingest.web.models.BulkIngestJob;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.File;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BulkFileProcessorServiceImplTest {

    @Mock
    private S3FileDownloader s3FileDownloader;
    @Mock
    private ExcelStreamingBatchReader excelStreamingBatchReader;
    @Mock
    private DelimitedStreamingBatchReader delimitedStreamingBatchReader;
    @Mock
    private BatchIngestionProcessor batchIngestionProcessor;
    @Mock
    private BulkIngestJobRepository bulkIngestJobRepository;

    private BulkFileProcessorServiceImpl bulkFileProcessorService;

    @org.junit.jupiter.api.BeforeEach
    void initService() {
        bulkFileProcessorService = new BulkFileProcessorServiceImpl(
                s3FileDownloader, excelStreamingBatchReader, delimitedStreamingBatchReader,
                batchIngestionProcessor, bulkIngestJobRepository);
    }

    @Test
    void processBulkFile_nullDetailReturnsEarly() {
        bulkFileProcessorService.processBulkFile(null);
        verifyNoInteractions(s3FileDownloader);
    }

    @Test
    void processBulkFile_skipsInProgressJob() {
        BulkIngestInitDetail detail = new BulkIngestInitDetail("f.xlsx", "pb");
        BulkIngestJob job = BulkIngestJob.builder().status(BulkIngestConstants.JOB_STATUS_IN_PROGRESS).build();
        when(bulkIngestJobRepository.findByFileName("f.xlsx")).thenReturn(Optional.of(job));
        bulkFileProcessorService.processBulkFile(detail);
        verifyNoInteractions(s3FileDownloader);
    }

    @Test
    void processBulkFile_nullDownloadMarksFailed() {
        BulkIngestInitDetail detail = new BulkIngestInitDetail("f.xlsx", "pb");
        when(bulkIngestJobRepository.findByFileName("f.xlsx")).thenReturn(Optional.empty());
        when(s3FileDownloader.downloadFileFromS3("f.xlsx")).thenReturn(null);
        bulkFileProcessorService.processBulkFile(detail);
        verify(bulkIngestJobRepository).updateJobStatus(any(), eq(BulkIngestConstants.JOB_STATUS_FAILED), eq(0), eq(0), anyLong());
    }

    @Test
    void processBulkFile_skipsCompletedJob() {
        BulkIngestInitDetail detail = new BulkIngestInitDetail("f.xlsx", "pb");
        BulkIngestJob job = BulkIngestJob.builder().status(BulkIngestConstants.JOB_STATUS_COMPLETED).build();
        when(bulkIngestJobRepository.findByFileName("f.xlsx")).thenReturn(Optional.of(job));

        bulkFileProcessorService.processBulkFile(detail);
        verifyNoInteractions(s3FileDownloader);
    }

    @Test
    void processBulkFile_processesExcelFile() throws Exception {
        BulkIngestInitDetail detail = new BulkIngestInitDetail("f.xlsx", "pb");
        when(bulkIngestJobRepository.findByFileName("f.xlsx")).thenReturn(Optional.empty());
        File temp = File.createTempFile("bulk", ".xlsx");
        when(s3FileDownloader.downloadFileFromS3("f.xlsx")).thenReturn(temp);
        when(excelStreamingBatchReader.processExcelFileInBatches(any(), any())).thenReturn(3);

        bulkFileProcessorService.processBulkFile(detail);
        verify(bulkIngestJobRepository).save(any());
        verify(bulkIngestJobRepository).updateJobStatus(any(), eq(BulkIngestConstants.JOB_STATUS_COMPLETED), eq(3), eq(0), anyLong());
    }

    @Test
    void processBulkFile_processesCsvViaDelimitedReader() throws Exception {
        BulkIngestInitDetail detail = BulkIngestInitDetail.builder().fileName("f.csv").stateCode("pb").build();
        when(bulkIngestJobRepository.findByFileName("f.csv")).thenReturn(Optional.empty());
        File temp = File.createTempFile("bulk", ".csv");
        when(s3FileDownloader.downloadFileFromS3("f.csv")).thenReturn(temp);
        when(delimitedStreamingBatchReader.processDelimitedFileInBatches(any(), any(), any())).thenReturn(4);

        bulkFileProcessorService.processBulkFile(detail);
        verify(delimitedStreamingBatchReader).processDelimitedFileInBatches(eq(temp), isNull(), any());
    }

    @Test
    void processBulkFile_downloadExceptionMarksFailed() throws Exception {
        BulkIngestInitDetail detail = new BulkIngestInitDetail("f.xlsx", "pb");
        when(bulkIngestJobRepository.findByFileName("f.xlsx")).thenReturn(Optional.empty());
        when(s3FileDownloader.downloadFileFromS3("f.xlsx")).thenThrow(new RuntimeException("s3 down"));

        bulkFileProcessorService.processBulkFile(detail);
        verify(bulkIngestJobRepository).updateJobStatus(any(), eq(BulkIngestConstants.JOB_STATUS_FAILED), eq(0), eq(0), anyLong());
    }

    @Test
    void processBulkFile_processesDelimitedFile() throws Exception {
        BulkIngestInitDetail detail = BulkIngestInitDetail.builder().fileName("f.psv").stateCode("pb").delimiter("|").build();
        when(bulkIngestJobRepository.findByFileName("f.psv")).thenReturn(Optional.empty());
        File temp = File.createTempFile("bulk", ".psv");
        when(s3FileDownloader.downloadFileFromS3("f.psv")).thenReturn(temp);
        when(delimitedStreamingBatchReader.processDelimitedFileInBatches(any(), any(), any())).thenReturn(2);

        bulkFileProcessorService.processBulkFile(detail);
        verify(delimitedStreamingBatchReader).processDelimitedFileInBatches(eq(temp), eq("|"), any());
    }
}