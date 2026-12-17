package org.egov.access.persistence.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import java.util.List;

import org.egov.access.domain.model.Action;
import org.egov.access.web.contract.action.ActionRequest;
import org.egov.common.contract.request.RequestInfo;
import org.json.JSONException;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.junit4.SpringRunner;
import org.springframework.web.client.RestTemplate;

@RunWith(SpringRunner.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
public class ActionRepositoryMdmsIntegrationTest {

	private static final String ROLE_ACTION_JSON = "{\"MdmsRes\":{\"ACCESSCONTROL-ROLEACTIONS\":{\"roleactions\":["
			+ "{\"actionid\":1},{\"actionid\":2}]}}}";

	private static final String ACTIONS_JSON = "{\"MdmsRes\":{\"ACCESSCONTROL-ACTIONS\":{\"actions\":["
			+ "{\"id\":1,\"name\":\"ActionOne\",\"displayName\":\"Action One\",\"url\":\"/one\",\"enabled\":true,"
			+ "\"orderNumber\":1,\"serviceCode\":\"SVC\",\"path\":\"mod.one\",\"queryParams\":\"a=1\"},"
			+ "{\"id\":2,\"name\":\"ActionTwo\",\"enabled\":\"true\",\"url\":\"/two\"}"
			+ "]}}}";

	@MockBean
	private RestTemplate restTemplate;

	@Autowired
	private ActionRepository actionRepository;

	@Test
	public void getAllMDMSActionsMapsMdmsResponse() throws JSONException, java.io.UnsupportedEncodingException {
		when(restTemplate.postForObject(any(String.class), any(), eq(String.class)))
				.thenReturn(ROLE_ACTION_JSON, ACTIONS_JSON);

		ActionRequest request = new ActionRequest();
		request.setRequestInfo(new RequestInfo());
		request.setTenantId("ap.public");
		request.setRoleCodes(List.of("CITIZEN"));
		request.setEnabled(true);

		List<Action> actions = actionRepository.getAllMDMSActions(request);

		assertThat(actions).hasSize(2);
		assertThat(actions.get(0).getName()).isEqualTo("ActionOne");
		assertThat(actions.get(0).isEnabled()).isTrue();
		assertThat(actions.get(1).isEnabled()).isTrue();
	}

	@Test
	public void getAllMDMSActionsUsesActionTestMasterWhenRequested() throws JSONException, java.io.UnsupportedEncodingException {
		String actionsTestJson = "{\"MdmsRes\":{\"ACCESSCONTROL-ACTIONS-TEST\":{\"customMaster\":[{\"id\":9,\"name\":\"T\",\"enabled\":false}]}}}";
		when(restTemplate.postForObject(any(String.class), any(), eq(String.class)))
				.thenReturn(ROLE_ACTION_JSON, actionsTestJson);

		ActionRequest request = new ActionRequest();
		request.setRequestInfo(new RequestInfo());
		request.setTenantId("ap.public");
		request.setRoleCodes(List.of("CITIZEN"));
		request.setActionMaster("customMaster");
		request.setEnabled(true);

		List<Action> actions = actionRepository.getAllMDMSActions(request);
		assertThat(actions).hasSize(1);
		assertThat(actions.get(0).getId()).isEqualTo(9L);
	}

	@Test
	public void getAllMDMSActionsUsesSearchFilterWhenEnabledNull() throws JSONException, java.io.UnsupportedEncodingException {
		when(restTemplate.postForObject(any(String.class), any(), eq(String.class)))
				.thenReturn(ROLE_ACTION_JSON, ACTIONS_JSON);

		ActionRequest request = new ActionRequest();
		request.setRequestInfo(new RequestInfo());
		request.setTenantId("state.tenant");
		request.setRoleCodes(List.of("CITIZEN"));

		List<Action> actions = actionRepository.getAllMDMSActions(request);

		assertThat(actions).hasSize(2);
		assertThat(actions.get(0).getTenantId()).isEqualTo("state.tenant");
	}
}