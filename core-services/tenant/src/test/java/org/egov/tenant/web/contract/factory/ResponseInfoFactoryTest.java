package org.egov.tenant.web.contract.factory;

import org.egov.common.contract.request.RequestInfo;
import org.egov.common.contract.response.ResponseInfo;
import org.junit.Test;

import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;

public class ResponseInfoFactoryTest {

    private final ResponseInfoFactory factory = new ResponseInfoFactory();

    @Test
    public void createResponseInfo_success_whenRequestInfoPresent() {
        RequestInfo requestInfo = RequestInfo.builder()
                .apiId("api")
                .ver("1.0")
                .msgId("msg-1")
                .ts(new Date(1_700_000_000_000L))
                .build();

        ResponseInfo info = factory.createResponseInfoFromRequestInfo(requestInfo, true);

        assertThat(info.getApiId()).isEqualTo("api");
        assertThat(info.getVer()).isEqualTo("1.0");
        assertThat(info.getMsgId()).isEqualTo("msg-1");
        assertThat(info.getResMsgId()).isEqualTo("msg-1");
        assertThat(info.getStatus()).isEqualTo("successful");
        assertThat(info.getTs()).isNotEmpty();
    }

    @Test
    public void createResponseInfo_failed_whenSuccessFalse() {
        ResponseInfo info = factory.createResponseInfoFromRequestInfo(null, false);
        assertThat(info.getStatus()).isEqualTo("failed");
        assertThat(info.getApiId()).isEmpty();
        assertThat(info.getResMsgId()).isEmpty();
    }
}