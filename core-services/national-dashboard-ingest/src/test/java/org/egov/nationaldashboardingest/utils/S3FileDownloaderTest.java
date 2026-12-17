package org.egov.nationaldashboardingest.utils;

import org.egov.nationaldashboardingest.config.ApplicationProperties;
import org.egov.tracer.model.CustomException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class S3FileDownloaderTest {

    @Mock
    private ApplicationProperties applicationProperties;

    @InjectMocks
    private S3FileDownloader s3FileDownloader;

    @Test
    void downloadFileFromS3_invalidCredentialsThrowsCustomException() {
        when(applicationProperties.getAwsS3AccessKey()).thenReturn("invalid");
        when(applicationProperties.getAwsS3SecretKey()).thenReturn("invalid");
        when(applicationProperties.getAwsS3Region()).thenReturn("us-east-1");
        when(applicationProperties.getAwsS3Bucket()).thenReturn("bucket");
        when(applicationProperties.getBulkIngestTempDir()).thenReturn("/tmp");

        assertThrows(CustomException.class, () -> s3FileDownloader.downloadFileFromS3("key/file.xlsx"));
    }
}