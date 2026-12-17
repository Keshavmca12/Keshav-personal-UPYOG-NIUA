package org.egov.tenant.web.adapter;

import org.egov.common.contract.response.ErrorResponse;
import org.egov.tenant.domain.model.Tenant;
import org.junit.Test;

import static org.assertj.core.api.Assertions.assertThat;

public class DuplicateTenantCodeErrorAdapterTest {

    @Test
    public void adapt_returnsDuplicateCodeError() {
        DuplicateTenantCodeErrorAdapter adapter = new DuplicateTenantCodeErrorAdapter();
        ErrorResponse response = adapter.adapt(Tenant.builder().code("AP.KURNOOL").build());
        assertThat(response.getError().getFields()).hasSize(1);
        assertThat(response.getError().getFields().get(0).getField()).isEqualTo("code");
    }
}