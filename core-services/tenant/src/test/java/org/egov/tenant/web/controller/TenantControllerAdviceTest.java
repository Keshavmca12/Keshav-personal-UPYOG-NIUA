package org.egov.tenant.web.controller;

import org.egov.common.contract.response.ErrorResponse;
import org.egov.tenant.domain.exception.DuplicateTenantCodeException;
import org.egov.tenant.domain.exception.InvalidTenantDetailsException;
import org.egov.tenant.domain.exception.TenantInvalidCodeException;
import org.egov.tenant.domain.model.City;
import org.egov.tenant.domain.model.Tenant;
import org.junit.Test;

import static org.assertj.core.api.Assertions.assertThat;

public class TenantControllerAdviceTest {

    private final TenantControllerAdvice advice = new TenantControllerAdvice();

    @Test
    public void handleInvalidTenantDetailsException_returnsErrorResponse() {
        Tenant tenant = Tenant.builder().code("c").build();
        ErrorResponse response = advice.handleInvalidTenantDetailsException(new InvalidTenantDetailsException(tenant));
        assertThat(response.getError()).isNotNull();
        assertThat(response.getError().getFields()).isNotEmpty();
    }

    @Test
    public void handleDuplicateTenantCodeException_returnsErrorResponse() {
        Tenant tenant = Tenant.builder().code("c").build();
        ErrorResponse response = advice.handleDuplicateTenantCodeException(new DuplicateTenantCodeException(tenant));
        assertThat(response.getError().getMessage()).contains("already exists");
    }

    @Test
    public void handleTenantInvalidCodeException_returnsErrorResponse() {
        City city = City.builder().name("n").ulbGrade("g").build();
        Tenant tenant = Tenant.builder().code("c").name("n").description("d").logoId("l").imageId("i")
                .domainUrl("u").type("CITY").city(city).build();
        ErrorResponse response = advice.handleTenantCodeExitException(new TenantInvalidCodeException(tenant));
        assertThat(response.getError()).isNotNull();
    }
}