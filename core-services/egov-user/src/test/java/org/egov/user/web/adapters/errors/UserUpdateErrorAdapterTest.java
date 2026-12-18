package org.egov.user.web.adapters.errors;

import org.egov.common.contract.response.ErrorField;
import org.egov.common.contract.response.ErrorResponse;
import org.egov.user.domain.model.User;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(MockitoExtension.class)
class UserUpdateErrorAdapterTest {

    private final UserUpdateErrorAdapter errorAdapter = new UserUpdateErrorAdapter();

    @Test
    void adapt_missingTenant_reportsTenantMandatory() {
        User user = User.builder().username("alice").build();

        ErrorResponse errorResponse = errorAdapter.adapt(user);

        List<ErrorField> errorFields = errorResponse.getError().getFields();
        assertThat(errorFields).anyMatch(field ->
                "core-user.TENANT_MANDATORY".equals(field.getCode()) && "tenantId".equals(field.getField()));
    }

    @Test
    void adapt_validUser_returnsNoFieldErrors() {
        User user = User.builder().username("alice").tenantId("pb").build();

        ErrorResponse errorResponse = errorAdapter.adapt(user);

        assertThat(errorResponse.getError().getFields()).isEmpty();
    }
}