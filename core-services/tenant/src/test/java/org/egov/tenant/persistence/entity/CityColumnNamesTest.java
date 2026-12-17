package org.egov.tenant.persistence.entity;

import org.junit.Test;

import static org.assertj.core.api.Assertions.assertThat;

public class CityColumnNamesTest {

    @Test
    public void exposesJdbcColumnKeys() {
        assertThat(CityColumnNames.ulbGrade).isEqualTo("ulbgrade");
        assertThat(CityColumnNames.tenantCode).isEqualTo("tenantcode");
    }
}