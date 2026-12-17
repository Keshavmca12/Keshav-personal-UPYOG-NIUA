package org.egov.nationaldashboardingest.utils;

import org.egov.common.contract.request.RequestInfo;
import org.egov.common.contract.response.ResponseInfo;

/**
 * Builds standard UPYOG {@link ResponseInfo} envelopes from inbound {@link RequestInfo}.
 */
public final class ResponseInfoFactory {

    /** Platform placeholder response message id until correlation with egov-persister is wired. */
    private static final String DEFAULT_RES_MSG_ID = "uief87324";

    private ResponseInfoFactory() {
    }

    public static ResponseInfo createResponseInfoFromRequestInfo(final RequestInfo requestInfo, final boolean success) {
        final String apiId = requestInfo != null ? requestInfo.getApiId() : "";
        final String ver = requestInfo != null ? requestInfo.getVer() : "";
        Long ts = requestInfo != null ? requestInfo.getTs() : null;
        final String msgId = requestInfo != null ? requestInfo.getMsgId() : "";
        final String status = success ? "successful" : "failed";

        return ResponseInfo.builder()
                .apiId(apiId)
                .ver(ver)
                .ts(ts)
                .resMsgId(DEFAULT_RES_MSG_ID)
                .msgId(msgId)
                .status(status)
                .build();
    }
}