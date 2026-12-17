package org.egov.gis.web.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.egov.gis.models.GisRequest;
import org.egov.gis.models.GisResponse;
import org.egov.gis.service.GisService;
import org.egov.gis.support.GisTestData;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.junit4.SpringRunner;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Arrays;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@RunWith(SpringRunner.class)
@WebMvcTest(GisController.class)
public class GisControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private GisService gisService;

    @Test
    public void searchEntitiesWithPoints_returnsOk() throws Exception {
        GisRequest request = GisTestData.gisRequest();
        GisResponse response = GisResponse.builder()
                .tenantId(request.getTenantId())
                .businessService("PT")
                .totalCount(0)
                .entities(Arrays.asList())
                .build();
        when(gisService.getEntitiesWithPoints(any(GisRequest.class))).thenReturn(response);

        mockMvc.perform(post("/gis/v1/PT/points/_search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tenantId").value("pb.amritsar"));
    }

    @Test
    public void searchEntitiesWithPolygons_returnsOk() throws Exception {
        GisRequest request = GisTestData.gisRequest();
        when(gisService.getEntitiesWithPolygons(any(GisRequest.class)))
                .thenReturn(GisResponse.builder().tenantId("pb.amritsar").businessService("PT").totalCount(0).build());

        mockMvc.perform(post("/gis/v1/PT/polygons/_search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());
    }

    @Test
    public void searchEntitiesWithPoints_serviceError_returns500() throws Exception {
        when(gisService.getEntitiesWithPoints(any(GisRequest.class))).thenThrow(new RuntimeException("boom"));
        GisRequest request = GisTestData.gisRequest();

        mockMvc.perform(post("/gis/v1/PT/points/_search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isInternalServerError());
    }

    @Test
    public void getAvailableBusinessServices_returnsList() throws Exception {
        when(gisService.getAvailableBusinessServices()).thenReturn(Arrays.asList("PT", "ASSET"));

        mockMvc.perform(get("/gis/v1/business-services"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0]").value("PT"));
    }

    @Test
    public void searchEntitiesWithPolygons_serviceError_returns500() throws Exception {
        when(gisService.getEntitiesWithPolygons(any(GisRequest.class))).thenThrow(new RuntimeException("boom"));
        GisRequest request = GisTestData.gisRequest();

        mockMvc.perform(post("/gis/v1/PT/polygons/_search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isInternalServerError());
    }

    @Test
    public void getAvailableBusinessServices_error_returns500() throws Exception {
        when(gisService.getAvailableBusinessServices()).thenThrow(new RuntimeException("fail"));

        mockMvc.perform(get("/gis/v1/business-services"))
                .andExpect(status().isInternalServerError());
    }
}