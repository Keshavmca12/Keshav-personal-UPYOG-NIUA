package org.egov.user.web.adapters.errors;

import org.egov.common.contract.response.ErrorField;
import org.egov.common.contract.response.ErrorResponse;
import org.egov.user.domain.model.User;
import org.egov.user.domain.model.enums.UserType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(MockitoExtension.class)
class UserRequestErrorAdapterTest {

    private final UserRequestErrorAdapter errorAdapter = new UserRequestErrorAdapter();

    @Test
    void adapt_missingRoles_reportsRolesMandatory() {
        User user = User.builder()
                .username("alice")
                .name("Alice")
                .mobileNumber("9876543210")
                .tenantId("pb")
                .type(UserType.CITIZEN)
                .build();

        ErrorResponse errorResponse = errorAdapter.adapt(user);

        List<ErrorField> errorFields = errorResponse.getError().getFields();
        assertThat(errorFields).anyMatch(field ->
                "core-user.ROLES_MANDATORY".equals(field.getCode()) && "roles".equals(field.getField()));
    }

    @Test
    void adapt_missingTenant_reportsTenantMandatory() {
        User user = User.builder()
                .username("alice")
                .name("Alice")
                .mobileNumber("9876543210")
                .type(UserType.CITIZEN)
                .roles(java.util.Set.of(org.egov.user.domain.model.Role.builder().code("CITIZEN").build()))
                .build();

        ErrorResponse errorResponse = errorAdapter.adapt(user);

        assertThat(errorResponse.getError().getFields())
                .anyMatch(field -> "core-user.TENANT_MANDATORY".equals(field.getCode()));
    }
}