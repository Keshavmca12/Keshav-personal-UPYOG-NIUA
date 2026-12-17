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
class UserUpdateErrorAdapterTest {
    @Mock User user;
    UserUpdateErrorAdapter adapter;

    @BeforeEach void init() { adapter = new UserUpdateErrorAdapter(); }

    @Test void errors() {
        when(user.isTenantIdAbsent()).thenReturn(true);
        when(user.isPermanentAddressInvalid()).thenReturn(true);
        when(user.isCorrespondenceAddressInvalid()).thenReturn(true);
        assertEquals(3, adapter.adapt(user).getError().getFields().size());
    }

    @Test void none() { assertEquals(0, adapter.adapt(user).getError().getFields().size()); }
}
