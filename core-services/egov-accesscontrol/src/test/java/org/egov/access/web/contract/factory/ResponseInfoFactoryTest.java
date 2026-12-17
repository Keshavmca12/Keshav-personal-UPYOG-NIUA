package org.egov.access.web.contract.factory;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Date;

import org.egov.common.contract.request.RequestInfo;
import org.egov.common.contract.response.ResponseInfo;
import org.junit.Test;

public class ResponseInfoFactoryTest {

	private final ResponseInfoFactory factory = new ResponseInfoFactory();

	@Test
	public void testCreateResponseInfoFromRequestInfoSuccess() {
		RequestInfo requestInfo = new RequestInfo();
		requestInfo.setVer("1.0");
		requestInfo.setMsgId("msg");
		requestInfo.setTs(new Date(1234567890L));

		ResponseInfo response = factory.createResponseInfoFromRequestInfo(requestInfo, Boolean.TRUE);

		assertThat(response.getApiId()).isEqualTo("org.egov.accesscontrol");
		assertThat(response.getVer()).isEqualTo("1.0");
		assertThat(response.getMsgId()).isEqualTo("msg");
		assertThat(response.getStatus()).isEqualTo("successful");
		assertThat(response.getResMsgId()).isEqualTo("uief87324");
	}

	@Test
	public void testCreateResponseInfoWhenRequestInfoNull() {
		ResponseInfo response = factory.createResponseInfoFromRequestInfo(null, Boolean.FALSE);
		assertThat(response.getStatus()).isEqualTo("failed");
		assertThat(response.getVer()).isEmpty();
		assertThat(response.getMsgId()).isEmpty();
	}

}