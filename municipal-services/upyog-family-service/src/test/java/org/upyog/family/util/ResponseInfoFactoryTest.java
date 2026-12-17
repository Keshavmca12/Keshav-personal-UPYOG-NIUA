package org.upyog.family.util;

import org.egov.common.contract.request.RequestInfo;
import org.egov.common.contract.response.ResponseInfo;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ResponseInfoFactoryTest {

    private final ResponseInfoFactory factory = new ResponseInfoFactory();

    @Test
    @DisplayName("createResponseInfoFromRequestInfo should echo request metadata on success")
    void createResponseInfo_Success() {
        RequestInfo requestInfo = RequestInfo.builder()
                .apiId("family")
                .ver("1.0")
                .ts(100L)
                .msgId("req-1")
                .build();

        ResponseInfo info = factory.createResponseInfoFromRequestInfo(requestInfo, true);

        assertEquals("family", info.getApiId());
        assertEquals("1.0", info.getVer());
        assertEquals(100L, info.getTs());
        assertEquals("req-1", info.getMsgId());
        assertEquals("successful", info.getStatus());
        assertNotNull(info.getResMsgId());
        assertTrue(info.getResMsgId().startsWith("uief-family-res-"));
    }

    @Test
    @DisplayName("createResponseInfoFromRequestInfo should mark failed status and default fields when request is null")
    void createResponseInfo_FailedWithNullRequest() {
        ResponseInfo info = factory.createResponseInfoFromRequestInfo(null, false);

        assertEquals("", info.getApiId());
        assertEquals("", info.getVer());
        assertEquals("", info.getMsgId());
        assertEquals("failed", info.getStatus());
        assertNotNull(info.getTs());
    }
}