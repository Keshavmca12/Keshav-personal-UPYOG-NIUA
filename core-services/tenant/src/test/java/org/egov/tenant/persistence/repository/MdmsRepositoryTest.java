package org.egov.tenant.persistence.repository;

import net.minidev.json.JSONArray;
import net.minidev.json.JSONObject;
import org.egov.common.contract.request.RequestInfo;
import org.egov.tenant.web.contract.MdmsResponse;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.runners.MockitoJUnitRunner;
import org.springframework.web.client.RestTemplate;

import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Matchers.any;
import static org.mockito.Matchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@RunWith(MockitoJUnitRunner.class)
public class MdmsRepositoryTest {

    @Mock
    private RestTemplate restTemplate;

    private MdmsRepository mdmsRepository;

    @Before
    public void setUp() {
        mdmsRepository = new MdmsRepository(restTemplate, "http://mdms", "/v1/_search");
    }

    @Test
    public void getByCriteria_returnsEmptyArrayWhenResponseMissing() {
        RequestInfo requestInfo = RequestInfo.builder().apiId("api").build();
        when(restTemplate.postForObject(eq("http://mdms/v1/_search"), any(), eq(MdmsResponse.class))).thenReturn(null);

        JSONArray result = mdmsRepository.getByCriteria("tenant", "mod", "masters", "code",
                Collections.singletonList("x"), requestInfo);

        assertThat(result).isEmpty();
    }

    @Test
    public void getByCriteria_returnsTenantArrayWhenPresent() {
        RequestInfo requestInfo = RequestInfo.builder().apiId("api").msgId("m1").build();
        JSONArray tenants = new JSONArray();
        tenants.add(new JSONObject());

        Map<String, Map<String, JSONArray>> moduleMap = new HashMap<>();
        Map<String, JSONArray> masterMap = new HashMap<>();
        masterMap.put("masters", tenants);
        moduleMap.put("mod", masterMap);

        MdmsResponse response = MdmsResponse.builder().mdmsRes(moduleMap).build();
        when(restTemplate.postForObject(eq("http://mdms/v1/_search"), any(), eq(MdmsResponse.class))).thenReturn(response);

        JSONArray result = mdmsRepository.getByCriteria("tenant", "mod", "masters", "code",
                Arrays.asList("AP.KURNOOL"), requestInfo);

        assertThat(result).hasSize(1);
        ArgumentCaptor<Object> captor = ArgumentCaptor.forClass(Object.class);
        verify(restTemplate).postForObject(eq("http://mdms/v1/_search"), captor.capture(), eq(MdmsResponse.class));
        assertThat(captor.getValue()).isNotNull();
    }

    @Test
    public void getByCriteria_omitsFilterWhenCodesEmpty() {
        RequestInfo requestInfo = RequestInfo.builder().build();
        when(restTemplate.postForObject(any(String.class), any(), eq(MdmsResponse.class))).thenReturn(null);

        mdmsRepository.getByCriteria("tenant", "mod", "masters", "code", null, requestInfo);

        verify(restTemplate).postForObject(eq("http://mdms/v1/_search"), any(), eq(MdmsResponse.class));
    }

    @Test
    public void getByCriteria_omitsFilterWhenCodesListEmpty() {
        RequestInfo requestInfo = RequestInfo.builder().build();
        when(restTemplate.postForObject(any(String.class), any(), eq(MdmsResponse.class))).thenReturn(null);

        mdmsRepository.getByCriteria("tenant", "mod", "masters", "code", Collections.<String>emptyList(), requestInfo);

        verify(restTemplate).postForObject(eq("http://mdms/v1/_search"), any(), eq(MdmsResponse.class));
    }

    @Test
    public void getByCriteria_returnsEmptyWhenModuleMissing() {
        RequestInfo requestInfo = RequestInfo.builder().apiId("api").ts(new Date()).build();
        MdmsResponse response = MdmsResponse.builder().mdmsRes(new HashMap<String, Map<String, JSONArray>>()).build();
        when(restTemplate.postForObject(any(String.class), any(), eq(MdmsResponse.class))).thenReturn(response);

        JSONArray result = mdmsRepository.getByCriteria("tenant", "mod", "masters", "code",
                Collections.singletonList("x"), requestInfo);

        assertThat(result).isEmpty();
    }

    @Test
    public void getByCriteria_returnsEmptyWhenMasterMissing() {
        RequestInfo requestInfo = RequestInfo.builder().build();
        Map<String, Map<String, JSONArray>> moduleMap = new HashMap<>();
        moduleMap.put("mod", new HashMap<String, JSONArray>());
        MdmsResponse response = MdmsResponse.builder().mdmsRes(moduleMap).build();
        when(restTemplate.postForObject(any(String.class), any(), eq(MdmsResponse.class))).thenReturn(response);

        JSONArray result = mdmsRepository.getByCriteria("tenant", "mod", "masters", "code",
                Collections.singletonList("x"), requestInfo);

        assertThat(result).isEmpty();
    }

    @Test
    public void getByCriteria_returnsEmptyWhenMasterValueNull() {
        RequestInfo requestInfo = RequestInfo.builder().build();
        Map<String, JSONArray> masterMap = new HashMap<>();
        masterMap.put("masters", null);
        Map<String, Map<String, JSONArray>> moduleMap = new HashMap<>();
        moduleMap.put("mod", masterMap);
        MdmsResponse response = MdmsResponse.builder().mdmsRes(moduleMap).build();
        when(restTemplate.postForObject(any(String.class), any(), eq(MdmsResponse.class))).thenReturn(response);

        JSONArray result = mdmsRepository.getByCriteria("tenant", "mod", "masters", "code",
                Collections.singletonList("x"), requestInfo);

        assertThat(result).isEmpty();
    }
}