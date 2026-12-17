package org.egov.filestore.repository.impl.minio;

import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

import io.minio.MinioClient;

@SpringBootTest(classes = { MinioClientFacade.class, MinioConfig.class })
@TestPropertySource(properties = { "isS3Enabled=true", "minio.url=http://localhost:9000", "aws.secretkey=key",
		"aws.key=secret", "fixed.bucketname=bucket", "fixed.bucket.region=region", "minio.source=minio" })
class MinioClientFacadeSpringTest {

	@Autowired
	private MinioClient minioClient;

	@Test
	void minioClientBeanCreated() {
		assertNotNull(minioClient);
	}
}