package org.egov.access.web.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.egov.access.TestConfiguration;
import org.egov.access.domain.model.ActionValidation;
import org.egov.access.domain.service.ActionService;
import org.egov.access.web.contract.factory.ResponseInfoFactory;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.junit4.SpringRunner;
import org.springframework.test.web.servlet.MockMvc;

@RunWith(SpringRunner.class)
@WebMvcTest(ActionController.class)
@Import(TestConfiguration.class)
public class ActionControllerAuthorizeValidateTest {

	@MockBean
	private ActionService actionService;

	@MockBean
	private ResponseInfoFactory responseInfoFactory;

	@Autowired
	private MockMvc mockMvc;

	@Test
	public void authorizeReturnsOkWhenAllowed() throws Exception {
		when(actionService.isAuthorized(any())).thenReturn(true);
		String body = "{\"RequestInfo\":{},\"AuthorizationRequest\":{\"roles\":[{\"code\":\"CITIZEN\",\"tenantId\":\"default\"}],\"uri\":\"/path\",\"tenantIds\":[\"default\"]}}";
		mockMvc.perform(post("/v1/actions/_authorize").contentType(MediaType.APPLICATION_JSON).content(body))
				.andExpect(status().isOk());
	}

	@Test
	public void authorizeReturnsUnauthorizedWhenDenied() throws Exception {
		when(actionService.isAuthorized(any())).thenReturn(false);
		String body = "{\"RequestInfo\":{},\"AuthorizationRequest\":{\"roles\":[{\"code\":\"CITIZEN\",\"tenantId\":\"default\"}],\"uri\":\"/path\",\"tenantIds\":[\"default\"]}}";
		mockMvc.perform(post("/v1/actions/_authorize").contentType(MediaType.APPLICATION_JSON).content(body))
				.andExpect(status().isUnauthorized());
	}

	@Test
	public void validateActionReturnsOk() throws Exception {
		when(actionService.validate(any())).thenReturn(ActionValidation.builder().allowed(true).build());
		String body = "{\"requestInfo\":{},\"validateAction\":{\"tenantRole\":{\"tenantId\":\"default\",\"roles\":[{\"code\":\"CITIZEN\"}]},\"actionUrl\":\"/test\"}}";
		mockMvc.perform(post("/v1/actions/_validate").contentType(MediaType.APPLICATION_JSON).content(body))
				.andExpect(status().isOk());
	}

	@Test
	public void searchActionsReturnsOk() throws Exception {
		when(actionService.getAllMDMSActions(any())).thenReturn(java.util.List.of());
		String body = "{\"RequestInfo\":{},\"roleCodes\":[\"CITIZEN\"],\"tenantId\":\"default\"}";
		mockMvc.perform(post("/v1/actions/_search").contentType(MediaType.APPLICATION_JSON).content(body))
				.andExpect(status().isOk());
	}
}