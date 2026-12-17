package org.egov.access.domain.model.authorize;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Set;

import org.egov.common.contract.request.RequestInfo;
import org.junit.Test;

import com.fasterxml.jackson.databind.ObjectMapper;

public class AuthorizeModelsTest {

	private final ObjectMapper mapper = new ObjectMapper();

	@Test
	public void testAuthorizationRequestWrapperRoundTrip() throws Exception {
		Role role = new Role();
		role.setCode("CITIZEN");
		role.setTenantId("default");
		AuthorizationRequest authorizationRequest = new AuthorizationRequest();
		authorizationRequest.setUri("/test");
		authorizationRequest.setTenantIds(Set.of("default"));
		authorizationRequest.setRoles(Set.of(role));
		AuthorizationRequestWrapper wrapper = new AuthorizationRequestWrapper(new RequestInfo(),
				authorizationRequest);

		String json = mapper.writeValueAsString(wrapper);
		AuthorizationRequestWrapper restored = mapper.readValue(json, AuthorizationRequestWrapper.class);

		assertThat(restored.getAuthorizationRequest().getUri()).isEqualTo("/test");
		assertThat(restored.getAuthorizationRequest().getRoles()).hasSize(1);
	}

	@Test
	public void testAuthorizeRoleEqualsUsesCodeAndTenant() {
		Role a = new Role(1L, "Citizen", "CITIZEN", "default");
		Role b = new Role(2L, "Other", "CITIZEN", "default");
		Role c = new Role(1L, "Citizen", "EMPLOYEE", "default");

		assertThat(a).isEqualTo(b);
		assertThat(a).isNotEqualTo(c);
	}

}