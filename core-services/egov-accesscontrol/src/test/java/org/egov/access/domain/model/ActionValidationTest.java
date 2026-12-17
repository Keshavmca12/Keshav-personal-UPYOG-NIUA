package org.egov.access.domain.model;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.Test;

public class ActionValidationTest {

	@Test
	public void testActionValidationContainsInfoAboutAnActionIsAllowedOrNot() {
		ActionValidation actionValidation = ActionValidation.builder().allowed(true).build();

		assertThat(actionValidation.isAllowed()).isTrue();
	}

}