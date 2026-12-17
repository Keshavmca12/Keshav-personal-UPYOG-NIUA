package org.egov.filestore.repository;

import static org.junit.jupiter.api.Assertions.assertNull;

import static org.mockito.Mockito.mock;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class AzureClientFacadeTest {

	@Test
	void skipsInitializationWhenAzureDisabled() {
		AzureClientFacade facade = new AzureClientFacade();
		ReflectionTestUtils.setField(facade, "isAzureEnabled", false);
		facade.run(mock(org.springframework.boot.ApplicationArguments.class));
		assertNull(facade.getAzureClient());
	}
}