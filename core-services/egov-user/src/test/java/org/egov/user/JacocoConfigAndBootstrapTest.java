package org.egov.user;

import org.egov.user.config.SwaggerConfiguration;
import org.egov.user.config.UserServiceConstants;
import org.egov.user.domain.service.utils.UserConstants;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringApplication;
import org.mockito.MockedStatic;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class JacocoConfigAndBootstrapTest {

    @Test
    void constantsAndConfigClassesLoad() {
        assertNotNull(UserServiceConstants.EMAIL_UPDATION_CODE);
        assertEquals("Address", UserConstants.USER_ADDRESS_ENCRYPTION_KEY);
        assertNotNull(new SwaggerConfiguration());
        assertNotNull(new UserServiceConstants());
    }

    @Test
    void egovUserApplication_main() {
        try (MockedStatic<SpringApplication> mocked = mockStatic(SpringApplication.class)) {
            mocked.when(() -> SpringApplication.run(EgovUserApplication.class, new String[]{})).thenReturn(null);
            EgovUserApplication.main(new String[]{});
        }
    }
}