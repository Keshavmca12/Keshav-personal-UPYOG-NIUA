package org.egov.access.util;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.Test;

public class UtilsTest {

	@Test
	public void testIsRegexUri() {
		assertThat(Utils.isRegexUri("/foo/{id}/bar")).isTrue();
		assertThat(Utils.isRegexUri("/foo/bar")).isFalse();
	}

	@Test
	public void testIsRegexUriMatch() {
		assertThat(Utils.isRegexUriMatch("/foo/{id}/bar", "/foo/abc/bar")).isTrue();
		assertThat(Utils.isRegexUriMatch("/foo/{id}/bar", "/foo/bar")).isFalse();
	}

}