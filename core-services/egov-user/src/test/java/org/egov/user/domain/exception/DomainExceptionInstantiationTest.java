package org.egov.user.domain.exception;

import org.egov.user.domain.model.*;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotNull;

class DomainExceptionInstantiationTest {

    @Test
    void allConstructors() {
        assertNotNull(new DuplicateUserNameException(UserSearchCriteria.builder().build()));
        assertNotNull(new InvalidLoggedInUserUpdatePasswordRequestException(null));
        assertNotNull(new InvalidNonLoggedInUserUpdatePasswordRequestException(null));
        assertNotNull(new InvalidOtpException(null));
        assertNotNull(new InvalidRoleCodeException("BAD"));
        assertNotNull(new InvalidUserCreateException(User.builder().build()));
        assertNotNull(new InvalidUserSearchCriteriaException(UserSearchCriteria.builder().build()));
        assertNotNull(new InvalidUserUpdateException(User.builder().build()));
        assertNotNull(new TenantIdMandatoryException());
        assertNotNull(new UserIdMandatoryException());
        assertNotNull(new UserNotFoundException(UserSearchCriteria.builder().build()));
    }
}