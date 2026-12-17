package org.egov.tenant.persistence.entity;

import org.junit.Test;

import static org.assertj.core.api.Assertions.assertThat;

public class TenantColumnNamesTest {

    @Test
    public void exposesJdbcColumnKeys() {
        assertThat(TenantColumnNames.id).isEqualTo("id");
        assertThat(TenantColumnNames.code).isEqualTo("code");
        assertThat(TenantColumnNames.helplineNumber).isEqualTo("helplinenumber");
    }
}