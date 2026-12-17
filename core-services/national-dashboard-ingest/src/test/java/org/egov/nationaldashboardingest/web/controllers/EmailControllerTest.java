package org.egov.nationaldashboardingest.web.controllers;

import jakarta.servlet.http.HttpServletResponse;
import org.egov.common.contract.request.RequestInfo;
import org.egov.nationaldashboardingest.service.StateFetchService;
import org.egov.nationaldashboardingest.service.StateListDB;
import org.egov.nationaldashboardingest.utils.EmailUtil;
import org.egov.nationaldashboardingest.utils.ExcelUtil;
import org.egov.nationaldashboardingest.web.models.RequestInfoWrapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Map;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EmailControllerTest {

    @Mock
    private StateFetchService stateFetch;
    @Mock
    private EmailUtil emailUtil;
    @Mock
    private StateListDB stateListDB;
    @Mock
    private ExcelUtil excelUtil;
    @Mock
    private HttpServletResponse response;

    @InjectMocks
    private EmailController emailController;

    @Test
    void sendEmailtoMissingState_delegates() throws Exception {
        RequestInfo requestInfo = RequestInfo.builder().build();
        RequestInfoWrapper wrapper = RequestInfoWrapper.builder().requestInfo(requestInfo).build();
        Map<String, Map<String, Object>> states = Map.of("PB", Map.of("email", "a@b.com"));
        when(stateFetch.stateList(requestInfo)).thenReturn(states);

        emailController.sendEmailtoMissingState(wrapper, response);
        verify(emailUtil).sendEmail(requestInfo, states);
    }
}