package org.egov.tenant.web.adapter;

import org.egov.common.contract.response.ErrorResponse;
import org.egov.tenant.domain.model.City;
import org.egov.tenant.domain.model.Tenant;
import org.junit.Test;

import static org.assertj.core.api.Assertions.assertThat;

public class TenantCodeErrorAdapterTest {

    @Test
    public void adapt_returnsInvalidTenantCodeError() {
        City city = City.builder().name("Bengaluru").ulbGrade("Municipality").build();
        Tenant tenant = Tenant.builder().code("missing").name("n").description("d").logoId("l").imageId("i")
                .domainUrl("http://x").type("CITY").city(city).build();
        TenantCodeErrorAdapter adapter = new TenantCodeErrorAdapter();
        ErrorResponse response = adapter.adapt(tenant);
        assertThat(response.getError().getFields()).isNotEmpty();
        assertThat(response.getError().getFields().get(0).getField()).isEqualTo("code");
    }
}