package org.egov.access.domain.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import org.egov.access.domain.model.ActionContainer;
import org.egov.access.domain.model.authorize.AuthorizationRequest;
import org.egov.access.domain.model.authorize.Role;
import org.egov.access.persistence.repository.ActionRepository;
import org.egov.access.persistence.repository.BaseRepository;
import org.egov.access.persistence.repository.MdmsRepository;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;

@RunWith(MockitoJUnitRunner.class)
public class ActionServiceAuthorizeTest {

	@Mock
	private BaseRepository repository;

	@Mock
	private ActionRepository actionRepository;

	@Mock
	private MdmsRepository mdmsRepository;

	private ActionService actionService;

	@Before
	public void before() {
		actionService = new ActionService(repository, actionRepository, mdmsRepository);
	}

	@Test
	public void testIsAuthorizedAllowsMatchingUri() {
		ActionContainer container = new ActionContainer();
		container.getUris().add("/pgr/receivingmode");
		when(mdmsRepository.fetchRoleActionData("default")).thenReturn(Map.of("CITIZEN", container));

		AuthorizationRequest request = new AuthorizationRequest();
		request.setUri("/pgr/receivingmode");
		request.setTenantIds(Set.of("default"));
		Role role = new Role();
		role.setCode("CITIZEN");
		role.setTenantId("default");
		request.setRoles(new HashSet<>(Set.of(role)));

		assertThat(actionService.isAuthorized(request)).isTrue();
	}

	@Test
	public void testIsAuthorizedRejectsUnknownUri() {
		ActionContainer container = new ActionContainer();
		container.getUris().add("/other");
		when(mdmsRepository.fetchRoleActionData("default")).thenReturn(Map.of("CITIZEN", container));

		AuthorizationRequest request = new AuthorizationRequest();
		request.setUri("/pgr/receivingmode");
		request.setTenantIds(Set.of("default"));
		Role role = new Role();
		role.setCode("CITIZEN");
		role.setTenantId("default");
		request.setRoles(new HashSet<>(Set.of(role)));

		assertThat(actionService.isAuthorized(request)).isFalse();
	}

}