package org.egov.wf.web.controllers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.util.List;

import org.egov.common.contract.request.RequestInfo;
import org.egov.common.contract.response.ResponseInfo;
import org.egov.wf.service.BusinessMasterService;
import org.egov.wf.util.ResponseInfoFactory;
import org.egov.wf.web.models.BusinessService;
import org.egov.wf.web.models.BusinessServiceSearchCriteria;
import org.egov.wf.web.models.RequestInfoWrapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import com.fasterxml.jackson.databind.ObjectMapper;

@ExtendWith(MockitoExtension.class)
class BusinessServiceControllerCoverageTest {

    @Mock
    private BusinessMasterService businessMasterService;
    @Mock
    private ResponseInfoFactory responseInfoFactory;

    private BusinessServiceController controller;

    @BeforeEach
    void setUp() {
        controller = new BusinessServiceController(businessMasterService, responseInfoFactory, new ObjectMapper());
    }

    @Test
    void searchReturnsBusinessServices() {
        when(businessMasterService.search(any())).thenReturn(List.of(BusinessService.builder().businessService("BS").build()));
        when(responseInfoFactory.createResponseInfoFromRequestInfo(any(), any(Boolean.class)))
                .thenReturn(ResponseInfo.builder().status("successful").build());

        RequestInfoWrapper wrapper = RequestInfoWrapper.builder().requestInfo(new RequestInfo()).build();
        BusinessServiceSearchCriteria criteria = new BusinessServiceSearchCriteria();
        assertEquals(HttpStatus.OK, controller.search(criteria, wrapper).getStatusCode());
    }
}