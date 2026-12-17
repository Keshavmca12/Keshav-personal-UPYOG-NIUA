package org.egov.nationaldashboardingest.utils;

import org.egov.common.contract.request.RequestInfo;
import org.egov.nationaldashboardingest.config.ApplicationProperties;
import org.egov.nationaldashboardingest.producer.Producer;
import org.egov.nationaldashboardingest.web.models.Attachments;
import org.egov.nationaldashboardingest.web.models.EmailRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EmailUtilTest {

    @Mock
    private Producer producer;
    @Mock
    private ApplicationProperties appProp;
    @Mock
    private ExcelUtil excelUtil;

    @InjectMocks
    private EmailUtil emailUtil;

    @Test
    void createEmailRequest_andSendEmail() throws Exception {
        Map<String, Map<String, Object>> stateList = Map.of(
                "Punjab", Map.of("email", "a@b.com", "nodalOfficer", "Officer", "ULBs", List.of("pg.citya")));
        Attachments attachment = new Attachments();
        attachment.setFileName("Punjab.xlsx");
        attachment.setContent(new byte[]{1});
        when(excelUtil.generateExcelFiles(stateList)).thenReturn(List.of(attachment));

        RequestInfo requestInfo = RequestInfo.builder().build();
        List<EmailRequest> requests = emailUtil.createEmailRequest(requestInfo, stateList);
        assertEquals(1, requests.size());
        assertNotNull(requests.get(0).getEmail().getSubject());

        when(appProp.getEmailNotifTopic()).thenReturn("email-topic");
        emailUtil.sendEmail(requestInfo, stateList);
        verify(producer).push(eq("email-topic"), any(EmailRequest.class));
    }
}