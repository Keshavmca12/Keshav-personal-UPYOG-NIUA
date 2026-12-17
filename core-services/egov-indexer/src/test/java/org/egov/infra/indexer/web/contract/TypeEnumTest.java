package org.egov.infra.indexer.web.contract;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TypeEnumTest {

	@Test
	void fromValue_andToString_coverAllConstants() {
		for (TypeEnum type : TypeEnum.values()) {
			assertThat(TypeEnum.fromValue(type.toString())).isEqualTo(type);
		}
		assertThat(TypeEnum.fromValue("unknown")).isNull();
	}
}