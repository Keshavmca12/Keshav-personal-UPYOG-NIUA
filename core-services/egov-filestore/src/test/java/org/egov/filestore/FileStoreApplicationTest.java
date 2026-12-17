package org.egov.filestore;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;

import com.fasterxml.jackson.databind.ObjectMapper;

class FileStoreApplicationTest {

	@Test
	void jacksonConverterBeanConfiguration() {
		FileStoreApplication app = new FileStoreApplication();
		org.springframework.test.util.ReflectionTestUtils.setField(app, "timeZone", "UTC");
		MappingJackson2HttpMessageConverter converter = app.jacksonConverter();
		assertNotNull(converter.getObjectMapper());
		assertTrue(converter.getObjectMapper().isEnabled(
				com.fasterxml.jackson.databind.MapperFeature.ACCEPT_CASE_INSENSITIVE_PROPERTIES));
	}

	@Test
	void objectMapperBean() {
		FileStoreApplication app = new FileStoreApplication();
		org.springframework.test.util.ReflectionTestUtils.setField(app, "timeZone", "UTC");
		ObjectMapper mapper = app.getObjectMapper();
		assertNotNull(mapper);
		assertNotNull(mapper.getSerializationConfig().getTimeZone());
	}
}