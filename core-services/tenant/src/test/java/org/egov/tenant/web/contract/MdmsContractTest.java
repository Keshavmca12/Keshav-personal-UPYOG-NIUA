package org.egov.tenant.web.contract;

import net.minidev.json.JSONArray;
import org.junit.Test;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

public class MdmsContractTest {

    @Test
    public void mdmsContracts() {
        MasterDetails master = MasterDetails.builder().name("masters").filter("[?(@.code)]").build();
        ModuleDetails module = ModuleDetails.builder().moduleName("tenant").masterDetails(new MasterDetails[]{master}).build();
        MdmsCriteria criteria = MdmsCriteria.builder().tenantId("default").moduleDetails(new ModuleDetails[]{module}).build();
        RequestInfo requestInfo = RequestInfo.builder().apiId("api").msgId("m").ts(1L).build();
        MdmsRequest request = MdmsRequest.builder().requestInfo(requestInfo).mdmsCriteria(criteria).build();

        assertThat(request.getMdmsCriteria().getTenantId()).isEqualTo("default");
        assertThat(master.getName()).isEqualTo("masters");

        Map<String, Map<String, JSONArray>> res = new HashMap<>();
        res.put("tenant", Collections.singletonMap("masters", new JSONArray()));
        MdmsResponse response = MdmsResponse.builder().mdmsRes(res).build();
        assertThat(response.getMdmsRes()).containsKey("tenant");
    }
}