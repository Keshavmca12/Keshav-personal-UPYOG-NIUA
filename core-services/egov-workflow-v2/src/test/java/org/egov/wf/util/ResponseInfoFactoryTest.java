package org.egov.wf.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.egov.common.contract.request.RequestInfo;
import org.egov.common.contract.response.ResponseInfo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;

@ContextConfiguration(classes = ResponseInfoFactory.class)
@ExtendWith(SpringExtension.class)
class ResponseInfoFactoryTest {

    @Autowired
    private ResponseInfoFactory responseInfoFactory;

    @Test
    void createResponseInfoFromRequestInfo_whenSuccess() {
        RequestInfo requestInfo = RequestInfo.builder().apiId("api").ver("1.0").msgId("msg").ts(1L).build();
        ResponseInfo response = responseInfoFactory.createResponseInfoFromRequestInfo(requestInfo, true);
        assertNotNull(response);
        assertEquals("api", response.getApiId());
        assertEquals("1.0", response.getVer());
        assertEquals("msg", response.getMsgId());
        assertEquals("successful", response.getStatus());
    }

    @Test
    void createResponseInfoFromRequestInfo_whenFailedAndNullRequestInfo() {
        ResponseInfo response = responseInfoFactory.createResponseInfoFromRequestInfo(null, false);
        assertNotNull(response);
        assertEquals("", response.getApiId());
        assertEquals("failed", response.getStatus());
    }
}