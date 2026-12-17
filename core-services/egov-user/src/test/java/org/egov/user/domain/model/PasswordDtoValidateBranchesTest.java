package org.egov.user.domain.model;

import org.egov.user.domain.exception.InvalidLoggedInUserUpdatePasswordRequestException;
import org.egov.user.domain.exception.InvalidNonLoggedInUserUpdatePasswordRequestException;
import org.egov.user.domain.model.enums.UserType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PasswordDtoValidateBranchesTest {

    private static LoggedInUserUpdatePasswordRequest loggedIn(String user, String tenant, UserType type, String oldP, String newP) {
        return LoggedInUserUpdatePasswordRequest.builder()
                .userName(user).tenantId(tenant).type(type).existingPassword(oldP).newPassword(newP).build();
    }

    @Test
    void loggedInValidate_eachMissingField() {
        assertDoesNotThrow(() -> loggedIn("u", "t", UserType.CITIZEN, "e", "n").validate());
        assertThrows(InvalidLoggedInUserUpdatePasswordRequestException.class,
                () -> loggedIn("", "t", UserType.CITIZEN, "e", "n").validate());
        assertThrows(InvalidLoggedInUserUpdatePasswordRequestException.class,
                () -> loggedIn("u", null, UserType.CITIZEN, "e", "n").validate());
        assertThrows(InvalidLoggedInUserUpdatePasswordRequestException.class,
                () -> loggedIn("u", "t", null, "e", "n").validate());
        assertThrows(InvalidLoggedInUserUpdatePasswordRequestException.class,
                () -> loggedIn("u", "t", UserType.CITIZEN, "", "n").validate());
        assertThrows(InvalidLoggedInUserUpdatePasswordRequestException.class,
                () -> loggedIn("u", "t", UserType.CITIZEN, "e", null).validate());
    }

    private static NonLoggedInUserUpdatePasswordRequest nonLoggedIn(String user, String tenant, UserType type, String otp, String newP) {
        return NonLoggedInUserUpdatePasswordRequest.builder()
                .userName(user).tenantId(tenant).type(type).otpReference(otp).newPassword(newP).build();
    }

    @Test
    void nonLoggedInValidate_eachMissingField() {
        assertDoesNotThrow(() -> nonLoggedIn("u", "t", UserType.CITIZEN, "o", "n").validate());
        assertThrows(InvalidNonLoggedInUserUpdatePasswordRequestException.class,
                () -> nonLoggedIn("u", "t", UserType.CITIZEN, "", "n").validate());
        assertThrows(InvalidNonLoggedInUserUpdatePasswordRequestException.class,
                () -> nonLoggedIn(null, "t", UserType.CITIZEN, "o", "n").validate());
        assertThrows(InvalidNonLoggedInUserUpdatePasswordRequestException.class,
                () -> nonLoggedIn("u", "", UserType.CITIZEN, "o", "n").validate());
        assertThrows(InvalidNonLoggedInUserUpdatePasswordRequestException.class,
                () -> nonLoggedIn("u", "t", null, "o", "n").validate());
        assertThrows(InvalidNonLoggedInUserUpdatePasswordRequestException.class,
                () -> nonLoggedIn("u", "t", UserType.CITIZEN, "o", "").validate());
    }
}