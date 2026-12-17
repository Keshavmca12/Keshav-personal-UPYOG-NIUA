package org.egov.tenant.web.controller;

import static org.mockito.Matchers.any;
import static org.mockito.Matchers.anyBoolean;
import static org.mockito.Matchers.anyListOf;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Collections;

import org.egov.common.contract.request.RequestInfo;
import org.egov.common.contract.response.ResponseInfo;
import org.egov.tenant.domain.model.City;
import org.egov.tenant.domain.model.Tenant;
import org.egov.tenant.domain.service.TenantService;
import org.egov.tenant.web.contract.factory.ResponseInfoFactory;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.runners.MockitoJUnitRunner;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@RunWith(MockitoJUnitRunner.class)
public class TenantControllerSearchTest {

    @Mock
    private TenantService tenantService;

    @Mock
    private ResponseInfoFactory responseInfoFactory;

    private MockMvc mockMvc;

    @Before
    public void setUp() {
        TenantController controller = new TenantController(tenantService, responseInfoFactory);
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new TenantControllerAdvice())
                .setMessageConverters(new MappingJackson2HttpMessageConverter())
                .build();
    }

    @Test
    public void search_returnsEmptyTenantsWhenServiceReturnsEmpty() throws Exception {
        when(tenantService.getTenants(anyListOf(String.class), any(RequestInfo.class)))
                .thenReturn(Collections.emptyList());
        when(responseInfoFactory.createResponseInfoFromRequestInfo(any(RequestInfo.class), anyBoolean()))
                .thenReturn(ResponseInfo.builder().apiId("emp").build());

        mockMvc.perform(post("/v1/tenant/_search")
                .param("code", "AP.KURNOOL")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"RequestInfo\":{\"apiId\":\"emp\"}}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tenant").isArray())
                .andExpect(jsonPath("$.tenant").isEmpty());
    }

    @Test
    public void search_mapsDomainTenantsToContract() throws Exception {
        City city = City.builder().name("Bengaluru").ulbGrade("Municipality").build();
        Tenant domain = Tenant.builder()
                .code("AP.KURNOOL")
                .name("kurnool")
                .description("description")
                .logoId("logoId")
                .imageId("imageId")
                .domainUrl("domainUrl")
                .type("CITY")
                .city(city)
                .build();
        when(tenantService.getTenants(anyListOf(String.class), any(RequestInfo.class)))
                .thenReturn(Collections.singletonList(domain));
        when(responseInfoFactory.createResponseInfoFromRequestInfo(any(RequestInfo.class), anyBoolean()))
                .thenReturn(ResponseInfo.builder().apiId("emp").build());

        mockMvc.perform(post("/v1/tenant/_search")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"RequestInfo\":{\"apiId\":\"emp\"}}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tenant[0].code").value("AP.KURNOOL"))
                .andExpect(jsonPath("$.tenant[0].city.name").value("Bengaluru"));
    }
}