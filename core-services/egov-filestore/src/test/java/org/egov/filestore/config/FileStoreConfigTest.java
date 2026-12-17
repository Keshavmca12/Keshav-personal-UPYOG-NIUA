package org.egov.filestore.config;

import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

@SpringBootTest(classes = FileStoreConfig.class)
@TestPropertySource(properties = {
		"image.charset.type=ISO-8859-1",
		"allowed.formats.map={txt:{'text/plain'}}",
		"image.small=_small", "image.medium=_medium", "image.large=_large",
		"image.small.width=120", "image.medium.width=200", "image.large.width=500",
		"presigned.url.expiry.time.in.secs=3600", "image.formats=png,jpg"
})
class FileStoreConfigTest {

	@Autowired
	private FileStoreConfig fileStoreConfig;

	@Test
	void postConstructEnrichesAllowedKeySet() {
		assertNotNull(fileStoreConfig.getAllowedKeySet());
		assertNotNull(fileStoreConfig.getImageSmall());
	}
}