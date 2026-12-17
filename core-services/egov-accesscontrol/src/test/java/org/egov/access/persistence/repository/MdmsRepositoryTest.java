package org.egov.access.persistence.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.egov.access.domain.model.ActionContainer;
import org.egov.mdms.model.MdmsCriteriaReq;
import org.egov.tracer.model.CustomException;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestTemplate;

import com.fasterxml.jackson.databind.ObjectMapper;

@RunWith(MockitoJUnitRunner.class)
public class MdmsRepositoryTest {

	@Mock
	private RestTemplate restTemplate;

	@InjectMocks
	private MdmsRepository mdmsRepository;

	private final ObjectMapper objectMapper = new ObjectMapper();

	@Before
	public void setUp() {
		ReflectionTestUtils.setField(mdmsRepository, "objectMapper", objectMapper);
		ReflectionTestUtils.setField(mdmsRepository, "url", "http://mdms/_search");
		ReflectionTestUtils.setField(mdmsRepository, "roleActionModule", "ACCESSCONTROL-ROLEACTIONS");
		ReflectionTestUtils.setField(mdmsRepository, "actionModule", "ACCESSCONTROL-ACTIONS-TEST");
		ReflectionTestUtils.setField(mdmsRepository, "roleActionMaster", "roleactions");
		ReflectionTestUtils.setField(mdmsRepository, "actionMaster", "actions-test");
		ReflectionTestUtils.setField(mdmsRepository, "actionFilter", "[*]");
	}

	@Test
	public void testFetchRoleActionDataBuildsRoleToUriMap() {
		Map<String, Object> action = new HashMap<>();
		action.put("id", 1);
		action.put("url", "/plain/path");
		Map<String, Object> regexAction = new HashMap<>();
		regexAction.put("id", 2);
		regexAction.put("url", "/foo/{id}/bar");

		Map<String, Object> roleAction1 = new HashMap<>();
		roleAction1.put("rolecode", "CITIZEN");
		roleAction1.put("actionid", 1);
		Map<String, Object> roleAction2 = new HashMap<>();
		roleAction2.put("rolecode", "CITIZEN");
		roleAction2.put("actionid", 2);

		Map<String, List<?>> actionModule = Map.of("actions-test", List.of(action, regexAction));
		Map<String, List<?>> roleModule = Map.of("roleactions", List.of(roleAction1, roleAction2));

		Map<String, Map<String, List<?>>> mdmsRes = new HashMap<>();
		mdmsRes.put("ACCESSCONTROL-ACTIONS-TEST", actionModule);
		mdmsRes.put("ACCESSCONTROL-ROLEACTIONS", roleModule);

		Map<String, Object> response = Map.of("MdmsRes", mdmsRes);
		when(restTemplate.postForObject(eq("http://mdms/_search"), any(MdmsCriteriaReq.class), eq(Map.class)))
				.thenReturn(response);

		Map<String, ActionContainer> result = mdmsRepository.fetchRoleActionData("default");

		assertThat(result).containsKey("CITIZEN");
		assertThat(result.get("CITIZEN").getUris()).contains("/plain/path");
		assertThat(result.get("CITIZEN").getRegexUris()).contains("/foo/{id}/bar");
	}

	@Test
	public void testFetchRoleActionDataThrowsWhenDataMissing() {
		Map<String, Object> response = Map.of("MdmsRes", Collections.emptyMap());
		when(restTemplate.postForObject(eq("http://mdms/_search"), any(MdmsCriteriaReq.class), eq(Map.class)))
				.thenReturn(response);

		assertThatThrownBy(() -> mdmsRepository.fetchRoleActionData("default"))
				.isInstanceOf(CustomException.class);
	}

}