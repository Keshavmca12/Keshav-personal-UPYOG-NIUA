package org.egov.user.repository.builder;

import org.egov.user.domain.model.AddressSearchCriteria;
import org.egov.user.domain.model.enums.AddressType;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class AddressQueryBuilderTest {

    private final AddressQueryBuilder builder = new AddressQueryBuilder();

    @Test
    void getAddressQuery_byUserUuidList_bindsTwice() {
        List<Object> values = new ArrayList<>();
        String sql = builder.getAddressQuery(
                AddressSearchCriteria.builder().userUuids(Arrays.asList("u1", "u2")).build(), values);

        assertThat(sql).contains("uadd.user_uuid IN");
        assertThat(values).hasSize(4);
    }

    @Test
    void getAddressQuery_byUserIds() {
        List<Object> values = new ArrayList<>();
        String sql = builder.getAddressQuery(
                AddressSearchCriteria.builder().userIds(Arrays.asList(1L, 2L)).build(), values);

        assertThat(sql).contains("uadd.userid IN");
        assertThat(values).containsExactly(1L, 2L);
    }

    @Test
    void getAddressQuery_singleUserUuid_andDottedTenant() {
        List<Object> values = new ArrayList<>();
        String sql = builder.getAddressQuery(
                AddressSearchCriteria.builder()
                        .userUuid("uuid-1")
                        .tenantId("pb.city")
                        .addressType(AddressType.PERMANENT)
                        .city("Chandigarh")
                        .pinCode("160001")
                        .id(9L)
                        .status("ACTIVE")
                        .build(),
                values);

        assertThat(sql).contains("uadd.user_uuid = ?");
        assertThat(sql).contains("uadd.tenantid = ?");
        assertThat(sql).contains("uadd.type = ?");
        assertThat(values).contains("uuid-1", "pb.city", "pb", AddressType.PERMANENT.toString(), "Chandigarh", "160001", 9L, "active");
    }

    @Test
    void getAddressQuery_stateTenant_usesLikePattern() {
        List<Object> values = new ArrayList<>();
        builder.getAddressQuery(AddressSearchCriteria.builder().userId(7L).tenantId("pb").build(), values);

        assertThat(values).contains("pb", "pb.%");
    }
}