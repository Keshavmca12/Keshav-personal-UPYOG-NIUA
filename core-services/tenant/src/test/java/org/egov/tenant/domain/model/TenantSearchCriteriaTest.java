package org.egov.tenant.domain.model;

import org.junit.Test;

import java.util.Collections;

import static org.assertj.core.api.Assertions.assertThat;

public class TenantSearchCriteriaTest {

    @Test
    public void builderStoresTenantCodes() {
        TenantSearchCriteria criteria = TenantSearchCriteria.builder()
                .tenantCodes(Collections.singletonList("AP.KURNOOL"))
                .build();
        assertThat(criteria.getTenantCodes()).containsExactly("AP.KURNOOL");
    }
}