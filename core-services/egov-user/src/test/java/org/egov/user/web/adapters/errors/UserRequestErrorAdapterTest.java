package org.egov.user.web.adapters.errors;

import org.egov.user.domain.model.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserRequestErrorAdapterTest {
    @Mock User user;
    UserRequestErrorAdapter adapter;

    @BeforeEach void init() { adapter = new UserRequestErrorAdapter(); }

    @Test void allFields() {
        when(user.isTypeAbsent()).thenReturn(true);
        when(user.isMobileNumberAbsent()).thenReturn(true);
        when(user.isUsernameAbsent()).thenReturn(true);
        when(user.isNameAbsent()).thenReturn(true);
        when(user.isTenantIdAbsent()).thenReturn(true);
        when(user.isRolesAbsent()).thenReturn(true);
        when(user.isOtpReferenceAbsent()).thenReturn(true);
        when(user.isCorrespondenceAddressInvalid()).thenReturn(true);
        when(user.isPermanentAddressInvalid()).thenReturn(true);
        assertEquals(9, adapter.adapt(user).getError().getFields().size());
    }

    @Test void none() { assertEquals(0, adapter.adapt(user).getError().getFields().size()); }
}
