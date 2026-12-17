package org.egov.filestore.utils;

import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.ObjectMapper;

class StorageUtilNullRequestTest {

	@Test
	void returnsEmptyRequestInfoWhenArgumentNull() {
		StorageUtil util = new StorageUtil(new ObjectMapper());
		assertNotNull(util.getRequestInfo(null));
	}
}