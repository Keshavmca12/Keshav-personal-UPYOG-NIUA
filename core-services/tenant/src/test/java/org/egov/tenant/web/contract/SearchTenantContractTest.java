package org.egov.tenant.web.contract;

import org.egov.common.contract.request.RequestInfo;
import org.egov.common.contract.response.ResponseInfo;
import org.junit.Test;

import java.util.Collections;

import static org.assertj.core.api.Assertions.assertThat;

public class SearchTenantContractTest {

    @Test
    public void searchRequestAndResponse() {
        RequestInfo requestInfo = RequestInfo.builder().apiId("api").build();
        SearchTenantRequest request = new SearchTenantRequest(requestInfo);
        assertThat(request.getRequestInfo()).isEqualTo(requestInfo);

        SearchTenantRequest empty = new SearchTenantRequest();
        assertThat(empty.getRequestInfo()).isNull();

        Tenant tenant = Tenant.builder().code("c").build();
        SearchTenantResponse response = new SearchTenantResponse(
                ResponseInfo.builder().apiId("api").build(),
                Collections.singletonList(tenant));
        assertThat(response.getTenant()).hasSize(1);

        SearchTenantResponse emptyResponse = new SearchTenantResponse();
        assertThat(emptyResponse.getTenant()).isNull();
    }
}