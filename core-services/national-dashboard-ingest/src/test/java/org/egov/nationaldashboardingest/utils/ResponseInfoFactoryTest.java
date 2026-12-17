package org.egov.nationaldashboardingest.utils;

import org.egov.common.contract.request.RequestInfo;
import org.egov.common.contract.response.ResponseInfo;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ResponseInfoFactoryTest {

    @Test
    void createResponseInfoFromRequestInfo() {
        RequestInfo requestInfo = RequestInfo.builder().apiId("api").ver("1.0").msgId("m").ts(1L).build();
        ResponseInfo info = ResponseInfoFactory.createResponseInfoFromRequestInfo(requestInfo, true);
        assertEquals("api", info.getApiId());
        assertEquals("m", info.getMsgId());
        assertEquals("uief87324", info.getResMsgId());
        assertEquals("successful", info.getStatus());
    }

    @Test
    void createResponseInfo_nullRequestInfo() {
        ResponseInfo info = ResponseInfoFactory.createResponseInfoFromRequestInfo(null, false);
        assertEquals("", info.getApiId());
        assertEquals("failed", info.getStatus());
    }
}