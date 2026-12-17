package org.egov.tenant.domain.service;

import net.minidev.json.JSONArray;
import net.minidev.json.JSONObject;
import org.egov.common.contract.request.RequestInfo;
import org.egov.tenant.domain.model.Tenant;
import org.egov.tenant.persistence.repository.MdmsRepository;
import org.egov.tenant.persistence.repository.TenantRepository;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.junit4.SpringRunner;

import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Matchers.any;
import static org.mockito.Mockito.when;

@RunWith(SpringRunner.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
public class TenantServiceMdmsTest {

    @MockBean
    private TenantRepository tenantRepository;

    @MockBean
    private MdmsRepository mdmsRepository;

    @Autowired
    private TenantService tenantService;

    @Before
    public void stubEmptyByDefault() {
        when(mdmsRepository.getByCriteria(any(), any(), any(), any(), any(), any())).thenReturn(new JSONArray());
    }

    @Test
    public void getTenants_mapsMdmsJSONArrayToTenants() {
        JSONObject row = new JSONObject();
        row.put("code", "AP.KURNOOL");
        row.put("name", "kurnool");
        row.put("type", "CITY");
        JSONArray array = new JSONArray();
        array.add(row);
        when(mdmsRepository.getByCriteria(any(), any(), any(), any(), any(), any())).thenReturn(array);

        List<Tenant> tenants = tenantService.getTenants(Collections.singletonList("AP.KURNOOL"),
                RequestInfo.builder().apiId("api").build());

        assertThat(tenants).hasSize(1);
        assertThat(tenants.get(0).getCode()).isEqualTo("AP.KURNOOL");
    }
}