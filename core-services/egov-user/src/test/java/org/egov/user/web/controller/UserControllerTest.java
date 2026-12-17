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
import com.fasterxml.jackson.databind.ObjectMapper;
import org.egov.user.domain.model.Address;
import org.springframework.http.*;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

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

    @Test
    void details_withoutRoles() throws Exception {
        User auth = User.builder().id(1L).uuid("u").userName("n").roles(Set.of()).build();
        when(tokenService.getUser("tok")).thenReturn(new UserDetail(new SecureUser(auth), List.of()));
        mockMvc.perform(post("/_details").param("access_token", "tok"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.roles").isEmpty());
    }

    @Test
    void v1_search() throws Exception {
        when(userService.searchUsers(any(), anyBoolean(), any())).thenReturn(List.of(user()));
        mockMvc.perform(post("/v1/_search").contentType(MediaType.APPLICATION_JSON)
                .content(resources.getFileContents("getUserByIdRequest.json"))).andExpect(status().isOk());
    }

    @Test
    void search_setsActiveWhenNull() throws Exception {
        when(userService.searchUsers(any(), anyBoolean(), any())).thenReturn(List.of(user()));
        String body = """
                {"RequestInfo":{"apiId":"a"},"tenantId":"tenantId","userType":"CITIZEN"}""";
        mockMvc.perform(post("/_search").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk());
    }

    private static final String CREATE_BODY = """
            {"requestInfo":{"apiId":"a"},"user":{"userName":"u","name":"n","type":"CITIZEN","tenantId":"tenantId","mobileNumber":"9999999999"}}""";

    @Test
    void createCitizen() throws Exception {
        when(userService.createCitizen(any(), any())).thenReturn(user());
        mockMvc.perform(post("/citizen/_create").contentType(MediaType.APPLICATION_JSON).content(CREATE_BODY))
                .andExpect(status().isOk());
    }

    @Test
    void createCitizen_withRegistrationLogin() throws Exception {
        UserController controller = new UserController(userService, tokenService);
        ReflectionTestUtils.setField(controller, "mobileValidationWorkaroundEnabled", "false");
        ReflectionTestUtils.setField(controller, "IsValidationMandatory", false);
        ReflectionTestUtils.setField(controller, "isRegWithLoginEnabled", true);
        ReflectionTestUtils.setField(controller, "defaultSearchSize", 10);
        ReflectionTestUtils.setField(controller, "isDigiLockerRegistration", true);
        ReflectionTestUtils.setField(controller, "requesterServiceHost", "http://127.0.0.1:9");
        ReflectionTestUtils.setField(controller, "requesterServiceEndpoint", "/dx");
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
        when(userService.registerWithLogin(any(), any())).thenReturn(Map.of("token", "t"));
        mockMvc.perform(post("/citizen/_create").contentType(MediaType.APPLICATION_JSON).content(CREATE_BODY))
                .andExpect(status().isOk());
    }

    @Test
    void createUserWithoutValidation() throws Exception {
        when(userService.createUser(any(), any())).thenReturn(user());
        mockMvc.perform(post("/users/_createnovalidate").contentType(MediaType.APPLICATION_JSON).content(CREATE_BODY))
                .andExpect(status().isOk());
    }

    @Test
    void updateWithoutValidation_andProfile() throws Exception {
        when(userService.updateWithoutOtpValidation(any(), any())).thenReturn(user());
        when(userService.partialUpdate(any(), any())).thenReturn(user());
        String updateBody = """
                {"requestInfo":{"apiId":"a"},"user":{"userName":"u","name":"n","type":"CITIZEN","tenantId":"tenantId"}}""";
        mockMvc.perform(post("/users/_updatenovalidate").contentType(MediaType.APPLICATION_JSON).content(updateBody))
                .andExpect(status().isOk());
        mockMvc.perform(post("/profile/_update").contentType(MediaType.APPLICATION_JSON).content(updateBody))
                .andExpect(status().isOk());
    }

    @Test
    void addressEndpoints() throws Exception {
        Address address = Address.builder().city("c").address("a").pinCode("1").tenantId("t").build();
        when(userService.createAddress(anyString(), any())).thenReturn(address);
        when(userService.getAddress(anyString(), anyString())).thenReturn(List.of(address));
        when(userService.updateAddress(any())).thenReturn(address);
        ObjectMapper mapper = new ObjectMapper();
        String create = mapper.writeValueAsString(Map.of(
                "userUuid", "uuid", "address", address));
        mockMvc.perform(post("/_createAddress").contentType(MediaType.APPLICATION_JSON).content(create))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/_getAddress").param("uuid", "uuid").param("tenantId", "t"))
                .andExpect(status().isOk());
        mockMvc.perform(post("/_updateAddress").contentType(MediaType.APPLICATION_JSON).content(create))
                .andExpect(status().isOk());
    }

    @Test
    void v2Endpoints() throws Exception {
        when(userService.createUserWithAddressV2(any(), any())).thenReturn(user());
        when(userService.updateUserV2(any(), any())).thenReturn(user());
        when(userService.searchUsersV2(any(), anyBoolean(), any())).thenReturn(List.of(user()));
        String v2Create = """
                {"requestInfo":{"apiId":"a"},"user":{"userName":"u","name":"n","mobileNumber":"9999999999","type":"CITIZEN","tenantId":"t"}}""";
        mockMvc.perform(post("/users/v2/_create").contentType(MediaType.APPLICATION_JSON).content(v2Create))
                .andExpect(status().isOk());
        mockMvc.perform(post("/users/v2/_update").contentType(MediaType.APPLICATION_JSON).content(v2Create))
                .andExpect(status().isOk());
        String v2Search = """
                {"RequestInfo":{"apiId":"a"},"userType":"CITIZEN","tenantId":"t","pageSize":0}""";
        mockMvc.perform(post("/users/v2/_search").contentType(MediaType.APPLICATION_JSON).content(v2Search))
                .andExpect(status().isOk());
    }


    private static org.egov.user.domain.model.User user() {
        return org.egov.user.domain.model.User.builder().id(1L).uuid("u").username("u").name("n")
                .tenantId("t").type(UserType.CITIZEN).active(true).build();
    }
}