package org.egov.user.web.controller;

import org.egov.user.Resources;
import org.egov.user.domain.model.*;
import org.egov.user.domain.model.enums.UserType;
import org.egov.user.domain.service.TokenService;
import org.egov.user.domain.service.UserService;
import org.egov.user.web.contract.auth.Role;
import org.egov.user.web.contract.auth.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.MockedConstruction;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.*;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.client.RestTemplate;

import java.util.*;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class UserControllerTest {

    @Mock private UserService userService;
    @Mock private TokenService tokenService;
    private MockMvc mockMvc;
    private final Resources resources = new Resources();

    @BeforeEach
    void setUp() {
        UserController controller = new UserController(userService, tokenService);
        ReflectionTestUtils.setField(controller, "mobileValidationWorkaroundEnabled", "false");
        ReflectionTestUtils.setField(controller, "IsValidationMandatory", false);
        ReflectionTestUtils.setField(controller, "isRegWithLoginEnabled", false);
        ReflectionTestUtils.setField(controller, "defaultSearchSize", 10);
        ReflectionTestUtils.setField(controller, "isDigiLockerRegistration", true);
        ReflectionTestUtils.setField(controller, "requesterServiceHost", "http://127.0.0.1:9");
        ReflectionTestUtils.setField(controller, "requesterServiceEndpoint", "/dx");
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    void search_smoke() throws Exception {
        when(userService.searchUsers(any(), anyBoolean(), any())).thenReturn(List.of(user()));
        mockMvc.perform(post("/_search").contentType(MediaType.APPLICATION_JSON)
                .content(resources.getFileContents("getUserByIdRequest.json"))).andExpect(status().isOk());
    }

    @Test
    void details_withRoles() throws Exception {
        Role role = new Role(org.egov.user.domain.model.Role.builder().code("CITIZEN").name("C").tenantId("t").build());
        User auth = User.builder().id(1L).uuid("u").userName("n").roles(Set.of(role)).build();
        when(tokenService.getUser("tok")).thenReturn(new UserDetail(new SecureUser(auth), List.of()));
        mockMvc.perform(post("/_details").param("access_token", "tok"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.roles[0].code").value("CITIZEN"));
    }


    private static org.egov.user.domain.model.User user() {
        return org.egov.user.domain.model.User.builder().id(1L).uuid("u").username("u").name("n")
                .tenantId("t").type(UserType.CITIZEN).active(true).build();
    }
}