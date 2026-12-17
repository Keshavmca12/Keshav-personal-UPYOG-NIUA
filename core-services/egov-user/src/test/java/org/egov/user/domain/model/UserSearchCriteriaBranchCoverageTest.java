package org.egov.user.domain.model;

import org.egov.user.domain.exception.InvalidUserSearchCriteriaException;
import org.egov.user.domain.model.enums.UserType;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class UserSearchCriteriaBranchCoverageTest {

    @Test
    void validate_interService_withEachSearchField() {
        assertDoesNotThrow(() -> criteria("u", null, null, null, null, null, null, "pb", true).validate(true));
        assertDoesNotThrow(() -> criteria(null, "n", null, null, null, null, null, "pb", true).validate(true));
        assertDoesNotThrow(() -> criteria(null, null, "9", null, null, null, null, "pb", true).validate(true));
        assertDoesNotThrow(() -> criteria(null, null, null, "e", null, null, null, "pb", true).validate(true));
        assertDoesNotThrow(() -> criteria(null, null, null, null, List.of("uuid"), null, null, "pb", true).validate(true));
        assertDoesNotThrow(() -> criteria(null, null, null, null, null, List.of(1L), null, "pb", true).validate(true));
        assertDoesNotThrow(() -> criteria(null, null, null, null, null, null, List.of("R"), "pb", true).validate(true));
    }

    @Test
    void validate_external_withEachSearchField() {
        assertDoesNotThrow(() -> criteria("u", null, null, null, null, null, null, "pb", false).validate(false));
        assertDoesNotThrow(() -> criteria(null, "n", null, null, null, null, null, "pb", false).validate(false));
        assertDoesNotThrow(() -> criteria(null, null, "9", null, null, null, null, "pb", false).validate(false));
        assertDoesNotThrow(() -> criteria(null, null, null, "e", null, null, null, "pb", false).validate(false));
        assertDoesNotThrow(() -> criteria(null, null, null, null, List.of("u"), null, null, "pb", false).validate(false));
    }

    @Test
    void validate_emptySearch_throws() {
        assertThrows(InvalidUserSearchCriteriaException.class,
                () -> UserSearchCriteria.builder().build().validate(true));
        assertThrows(InvalidUserSearchCriteriaException.class,
                () -> UserSearchCriteria.builder().build().validate(false));
    }

    @Test
    void validate_missingTenant_whenRequired() {
        assertThrows(InvalidUserSearchCriteriaException.class,
                () -> criteria("u", null, null, null, null, null, null, null, true).validate(true));
        assertThrows(InvalidUserSearchCriteriaException.class,
                () -> criteria(null, "n", null, null, null, null, null, null, true).validate(true));
        assertThrows(InvalidUserSearchCriteriaException.class,
                () -> criteria(null, null, "9", null, null, null, null, null, true).validate(true));
        assertThrows(InvalidUserSearchCriteriaException.class,
                () -> criteria(null, null, null, null, null, null, List.of("R"), null, true).validate(true));

        assertThrows(InvalidUserSearchCriteriaException.class,
                () -> criteria("u", null, null, null, null, null, null, null, false).validate(false));
        assertThrows(InvalidUserSearchCriteriaException.class,
                () -> criteria(null, null, "9", null, null, null, null, null, false).validate(false));
        assertDoesNotThrow(() -> criteria(null, null, null, null, List.of("u"), null, null, null, false).validate(false));
    }

  @Test
  void builderDefaultsAndToString() {
      UserSearchCriteria c = UserSearchCriteria.builder()
              .tenantId("pb").userName("u").type(UserType.CITIZEN).fuzzyLogic(true)
              .alternatemobilenumber("alt").excludeAddressDetails(true).addressId("1").addressStatus("ACTIVE")
              .build();
      assertTrue(c.isFuzzyLogic());
      assertTrue(c.getExcludeAddressDetails());
      assertNotNull(c.toString());
  }

    private static UserSearchCriteria criteria(String userName, String name, String mobile, String email,
            List<String> uuid, List<Long> id, List<String> roleCodes, String tenantId, boolean inter) {
        return UserSearchCriteria.builder()
                .userName(userName).name(name).mobileNumber(mobile).emailId(email)
                .uuid(uuid).id(id).roleCodes(roleCodes).tenantId(tenantId).type(UserType.CITIZEN).build();
    }
}