package org.egov.wf.web.controllers;

import static org.mockito.Mockito.any;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.servlet.http.HttpServletRequest;

import java.util.ArrayList;

import org.egov.common.contract.request.RequestInfo;
import org.egov.common.contract.response.ResponseInfo;
import org.egov.wf.service.WorkflowService;
import org.egov.wf.util.ResponseInfoFactory;
import java.util.List;

import org.egov.wf.web.models.ProcessInstanceRequest;
import org.egov.wf.web.models.RequestInfoWrapper;
import org.egov.wf.web.models.StatusCountRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.test.web.servlet.result.MockMvcResultMatchers;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
@SuppressWarnings({"java:S5778"})

@ContextConfiguration(classes = {WorkflowController.class})
@ExtendWith(SpringExtension.class)
class WorkflowControllerTest {
    @MockBean
    private HttpServletRequest httpServletRequest;

    @MockBean
    private ObjectMapper objectMapper;

    @MockBean
    private ResponseInfoFactory responseInfoFactory;

    @Autowired
    private WorkflowController workflowController;

    @MockBean
    private WorkflowService workflowService;


    @Test
    void testProcessTransition() throws Exception {
        when(this.workflowService.transition((ProcessInstanceRequest) any())).thenReturn(new ArrayList<>());
        when(this.responseInfoFactory.createResponseInfoFromRequestInfo((RequestInfo) any(), (Boolean) any()))
                .thenReturn(new ResponseInfo());

        ProcessInstanceRequest processInstanceRequest = new ProcessInstanceRequest();
        processInstanceRequest.setProcessInstances(new ArrayList<>());
        processInstanceRequest.setRequestInfo(new RequestInfo());
        String content = (new ObjectMapper()).writeValueAsString(processInstanceRequest);
        MockHttpServletRequestBuilder requestBuilder = MockMvcRequestBuilders.post("/egov-wf/process/_transition")
                .contentType(MediaType.APPLICATION_JSON)
                .content(content);
        MockMvcBuilders.standaloneSetup(this.workflowController)
                .build()
                .perform(requestBuilder)
                .andExpect(MockMvcResultMatchers.status().isOk())
                .andExpect(MockMvcResultMatchers.content().contentType("application/json"))
                .andExpect(MockMvcResultMatchers.content()
                        .string(
                                "{\"ResponseInfo\":{\"apiId\":null,\"ver\":null,\"ts\":null,\"resMsgId\":null,\"msgId\":null,\"status\":null},"
                                        + "\"ProcessInstances\":[],\"totalCount\":null}"));
    }

    @Test
    void testOtherEndpoints() throws Exception {
        when(this.workflowService.search(any(), any())).thenReturn(new ArrayList<>());
        when(this.workflowService.getUserBasedProcessInstancesCount(any(), any())).thenReturn(1);
        when(this.workflowService.count(any(), any())).thenReturn(2);
        when(this.workflowService.escalatedApplicationsSearch(any(), any())).thenReturn(new ArrayList<>());
        when(this.workflowService.countEscalatedApplications(any(), any())).thenReturn(3);
        when(this.workflowService.statusCount(any(), any())).thenReturn(List.of());
        when(this.responseInfoFactory.createResponseInfoFromRequestInfo((RequestInfo) any(), (Boolean) any()))
                .thenReturn(new ResponseInfo());

        RequestInfoWrapper wrapper = new RequestInfoWrapper();
        wrapper.setRequestInfo(new RequestInfo());
        String wrapperJson = new ObjectMapper().writeValueAsString(wrapper);

        MockMvcBuilders.standaloneSetup(this.workflowController).build()
                .perform(MockMvcRequestBuilders.post("/egov-wf/process/_search").contentType(MediaType.APPLICATION_JSON)
                        .content(wrapperJson).param("tenantId", "pb"))
                .andExpect(MockMvcResultMatchers.status().isOk());
        MockMvcBuilders.standaloneSetup(this.workflowController).build()
                .perform(MockMvcRequestBuilders.post("/egov-wf/process/_count").contentType(MediaType.APPLICATION_JSON)
                        .content(wrapperJson))
                .andExpect(MockMvcResultMatchers.status().isOk());
        MockMvcBuilders.standaloneSetup(this.workflowController).build()
                .perform(MockMvcRequestBuilders.post("/egov-wf/escalate/_search").contentType(MediaType.APPLICATION_JSON)
                        .content(wrapperJson))
                .andExpect(MockMvcResultMatchers.status().isOk());
        MockMvcBuilders.standaloneSetup(this.workflowController).build()
                .perform(MockMvcRequestBuilders.post("/egov-wf/process/_nearingslacount")
                        .contentType(MediaType.APPLICATION_JSON).content(wrapperJson))
                .andExpect(MockMvcResultMatchers.status().isOk());

        StatusCountRequest statusCountRequest = new StatusCountRequest();
        statusCountRequest.setRequestInfo(new RequestInfo());
        String statusJson = new ObjectMapper().writeValueAsString(statusCountRequest);
        MockMvcBuilders.standaloneSetup(this.workflowController).build()
                .perform(MockMvcRequestBuilders.post("/egov-wf/process/_statuscount").contentType(MediaType.APPLICATION_JSON)
                        .content(statusJson).param("tenantId", "pb"))
                .andExpect(MockMvcResultMatchers.status().isOk());
    }
}
