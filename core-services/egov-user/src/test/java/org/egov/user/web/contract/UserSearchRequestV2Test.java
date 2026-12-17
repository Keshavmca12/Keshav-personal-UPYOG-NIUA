package org.egov.user.web.contract;

import org.egov.user.domain.model.enums.UserType;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class UserSearchRequestV2Test {
    @Test void toDomain() {
        UserSearchRequestV2 r = new UserSearchRequestV2();
        r.setUserType("CITIZEN");
        r.setPageSize(10);
        assertThat(r.toDomain().getType()).isEqualTo(UserType.CITIZEN);
        assertThat(r.toDomain().getLimit()).isEqualTo(10);
    }
}
