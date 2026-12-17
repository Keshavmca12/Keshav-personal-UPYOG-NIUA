package org.egov.user.web.contract;

import org.egov.user.domain.model.enums.UserType;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class UserSearchRequestV2Test {
    @Test void toDomain() {
        UserSearchRequestV2 r = new UserSearchRequestV2();
        r.setUserType("CITIZEN");
        r.setPageSize(10);
        assertThat(r.toDomain().getType()).isEqualTo(UserType.CITIZEN);
        assertThat(r.toDomain().getLimit()).isEqualTo(10);
    }

    @Test void accessors() {
        UserSearchRequestV2 r = new UserSearchRequestV2();
        r.setTenantId("pb"); r.setUserName("u"); r.setPageSize(5); r.setPageNumber(0);
        r.setRoleCodes(List.of("C")); r.setExcludeAddressDetails(true); r.setAddressId("1");
        assertNotNull(r.getTenantId());
        assertNotNull(r.toString());
    }
}
