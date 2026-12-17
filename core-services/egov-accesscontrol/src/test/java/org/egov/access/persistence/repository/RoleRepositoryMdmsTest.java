package org.egov.access.persistence.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import java.util.List;

import org.egov.access.domain.criteria.RoleSearchCriteria;
import org.egov.access.domain.model.Role;
import org.json.JSONException;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestTemplate;

@RunWith(MockitoJUnitRunner.class)
public class RoleRepositoryMdmsTest {

	@Mock
	private RestTemplate restTemplate;

	private RoleRepository roleRepository;

	@Before
	public void setUp() {
		roleRepository = new RoleRepository(null, restTemplate);
		ReflectionTestUtils.setField(roleRepository, "roleFilter", "[?(@.code IN [$code])]");
		ReflectionTestUtils.setField(roleRepository, "url", "http://mdms/_search");
		ReflectionTestUtils.setField(roleRepository, "rolePath", "$.MdmsRes.ACCESSCONTROL-ROLES.roles");
		ReflectionTestUtils.setField(roleRepository, "moduleName", "ACCESSCONTROL-ROLES");
		ReflectionTestUtils.setField(roleRepository, "rolesMaster", "roles");
	}

	@Test
	public void getAllMDMSRolesParsesResponse() throws JSONException, java.io.UnsupportedEncodingException {
		String mdms = "{\"MdmsRes\":{\"ACCESSCONTROL-ROLES\":{\"roles\":["
				+ "{\"code\":\"CITIZEN\",\"name\":\"Citizen\",\"description\":\"cit\"},"
				+ "{\"code\":\"EMP\",\"name\":\"Employee\"}"
				+ "]}}}";
		when(restTemplate.postForObject(eq("http://mdms/_search"), any(), eq(String.class))).thenReturn(mdms);

		RoleSearchCriteria criteria = RoleSearchCriteria.builder()
				.tenantId("ap.public")
				.codes(List.of("CITIZEN", "EMP"))
				.build();

		List<Role> roles = roleRepository.getAllMDMSRoles(criteria);

		assertThat(roles).hasSize(2);
		assertThat(roles.get(0).getCode()).isEqualTo("CITIZEN");
		assertThat(roles.get(1).getDescription()).isEmpty();
	}

	@Test
	public void getAllMDMSRolesHandlesDottedTenant() throws JSONException, java.io.UnsupportedEncodingException {
		String mdms = "{\"MdmsRes\":{\"ACCESSCONTROL-ROLES\":{\"roles\":[{\"code\":\"A\",\"name\":\"A\"}]}}}";
		when(restTemplate.postForObject(eq("http://mdms/_search"), any(), eq(String.class))).thenReturn(mdms);

		RoleSearchCriteria criteria = RoleSearchCriteria.builder()
				.tenantId("state.city")
				.codes(List.of("A"))
				.build();

		List<Role> roles = roleRepository.getAllMDMSRoles(criteria);
		assertThat(roles).hasSize(1);
	}
}