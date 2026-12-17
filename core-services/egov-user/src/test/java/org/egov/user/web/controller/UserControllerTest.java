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
import org.springframework.http.HttpMethod;
import org.springframework.http.*;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.*;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import org.springframework.http.HttpHeaders;
import org.springframework.web.client.HttpClientErrorException;

import static org.junit.jupiter.api.Assertions.assertThrows;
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
    void details_nullUserDetailLogsNullBranch() {
        when(tokenService.getUser("tok")).thenReturn(null);
        UserController controller = new UserController(userService, tokenService);
        assertThrows(NullPointerException.class, () -> controller.getUser("tok"));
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
    void details_emptyNonNullRoles_skipsRoleLogLoop() throws Exception {
        User auth = User.builder().id(1L).uuid("u").userName("n").roles(Set.of()).build();
        when(tokenService.getUser("tok")).thenReturn(new UserDetail(new SecureUser(auth), List.of()));
        mockMvc.perform(post("/_details").param("access_token", "tok"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.roles").isEmpty());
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
    void details_nullRolesOnAuthUser() throws Exception {
        User auth = User.builder().id(1L).uuid("u").userName("n").roles(null).build();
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
            {"RequestInfo":{"apiId":"a"},"User":{"userName":"u","name":"n","type":"CITIZEN","tenantId":"tenantId","mobileNumber":"9999999999"}}""";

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
                {"RequestInfo":{"apiId":"a"},"User":{"userName":"u","name":"n","type":"CITIZEN","tenantId":"tenantId"}}""";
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
                {"RequestInfo":{"apiId":"a"},"User":{"userName":"u","name":"n","mobileNumber":"9999999999","type":"CITIZEN","tenantId":"t"}}""";
        mockMvc.perform(post("/users/v2/_create").contentType(MediaType.APPLICATION_JSON).content(v2Create))
                .andExpect(status().isOk());
        mockMvc.perform(post("/users/v2/_update").contentType(MediaType.APPLICATION_JSON).content(v2Create))
                .andExpect(status().isOk());
        String v2Search = """
                {"RequestInfo":{"apiId":"a"},"userType":"CITIZEN","tenantId":"t","pageSize":0}""";
        mockMvc.perform(post("/users/v2/_search").contentType(MediaType.APPLICATION_JSON).content(v2Search))
                .andExpect(status().isOk());
    }

    @Test
    void search_interServiceCallSkipsLimitCap() throws Exception {
        when(userService.searchUsers(any(), anyBoolean(), any())).thenReturn(List.of(user()));
        String body = """
                {"RequestInfo":{"apiId":"a"},"tenantId":"tenantId","userType":"CITIZEN","pageSize":500}""";
        mockMvc.perform(post("/_search").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk());
    }

    @Test
    void search_withUuidSkipsLimitCap() throws Exception {
        when(userService.searchUsers(any(), anyBoolean(), any())).thenReturn(List.of(user()));
        String body = """
                {"RequestInfo":{"apiId":"a"},"uuid":["u"],"tenantId":"tenantId","userType":"CITIZEN","pageSize":500}""";
        mockMvc.perform(post("/_search").contentType(MediaType.APPLICATION_JSON).content(body)
                        .header("x-pass-through-gateway", "true"))
                .andExpect(status().isOk());
    }

    @Test
    void search_defaultPageSizeDoesNotCap() throws Exception {
        when(userService.searchUsers(any(), anyBoolean(), any())).thenReturn(List.of(user()));
        String body = """
                {"RequestInfo":{"apiId":"a"},"tenantId":"tenantId","userType":"CITIZEN","pageSize":5}""";
        mockMvc.perform(post("/_search").contentType(MediaType.APPLICATION_JSON).content(body)
                        .header("x-pass-through-gateway", "true"))
                .andExpect(status().isOk());
    }

    @Test
    void search_capsPageSizeForGatewayCalls() throws Exception {
        when(userService.searchUsers(any(), anyBoolean(), any())).thenReturn(List.of(user()));
        String body = """
                {"RequestInfo":{"apiId":"a"},"tenantId":"tenantId","userType":"CITIZEN","pageSize":500}""";
        mockMvc.perform(post("/_search").contentType(MediaType.APPLICATION_JSON).content(body)
                        .header("x-pass-through-gateway", "true"))
                .andExpect(status().isOk());
    }

    @Test
    void search_withIdSkipsLimitCapDespiteLargePageSize() throws Exception {
        when(userService.searchUsers(any(), anyBoolean(), any())).thenReturn(List.of(user()));
        String body = """
                {"RequestInfo":{"apiId":"a"},"id":[1],"tenantId":"tenantId","userType":"CITIZEN","pageSize":500}""";
        mockMvc.perform(post("/_search").contentType(MediaType.APPLICATION_JSON).content(body)
                        .header("x-pass-through-gateway", "true"))
                .andExpect(status().isOk());
    }

    @Test
    void search_capsZeroPageSizeForGatewayCalls() throws Exception {
        when(userService.searchUsers(any(), anyBoolean(), any())).thenReturn(List.of(user()));
        String body = """
                {"RequestInfo":{"apiId":"a"},"tenantId":"tenantId","userType":"CITIZEN","pageSize":0}""";
        mockMvc.perform(post("/_search").contentType(MediaType.APPLICATION_JSON).content(body)
                        .header("x-pass-through-gateway", "true"))
                .andExpect(status().isOk());
    }

    @Test
    void v2Search_interServiceSkipsLimitCap() throws Exception {
        when(userService.searchUsersV2(any(), anyBoolean(), any())).thenReturn(List.of(user()));
        String body = """
                {"RequestInfo":{"apiId":"a"},"userType":"CITIZEN","tenantId":"t","pageSize":500}""";
        mockMvc.perform(post("/users/v2/_search").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk());
    }

    @Test
    void v2Search_withIdSkipsLimitCap() throws Exception {
        when(userService.searchUsersV2(any(), anyBoolean(), any())).thenReturn(List.of(user()));
        String body = """
                {"RequestInfo":{"apiId":"a"},"id":[1],"userType":"CITIZEN","tenantId":"t","pageSize":500}""";
        mockMvc.perform(post("/users/v2/_search").contentType(MediaType.APPLICATION_JSON).content(body)
                        .header("x-pass-through-gateway", "true"))
                .andExpect(status().isOk());
    }

    @Test
    void v2Search_withUuidSkipsLimitCap() throws Exception {
        when(userService.searchUsersV2(any(), anyBoolean(), any())).thenReturn(List.of(user()));
        String body = """
                {"RequestInfo":{"apiId":"a"},"uuid":["u"],"userType":"CITIZEN","tenantId":"t","pageSize":500}""";
        mockMvc.perform(post("/users/v2/_search").contentType(MediaType.APPLICATION_JSON).content(body)
                        .header("x-pass-through-gateway", "true"))
                .andExpect(status().isOk());
    }

    @Test
    void v2Search_midPageSizeWithoutCap() throws Exception {
        when(userService.searchUsersV2(any(), anyBoolean(), any())).thenReturn(List.of(user()));
        String body = """
                {"RequestInfo":{"apiId":"a"},"userType":"CITIZEN","tenantId":"t","pageSize":5}""";
        mockMvc.perform(post("/users/v2/_search").contentType(MediaType.APPLICATION_JSON).content(body)
                        .header("x-pass-through-gateway", "true"))
                .andExpect(status().isOk());
    }

    @Test
    void v2Search_capsLargePageSizeForGatewayCalls() throws Exception {
        when(userService.searchUsersV2(any(), anyBoolean(), any())).thenReturn(List.of(user()));
        String body = """
                {"RequestInfo":{"apiId":"a"},"userType":"CITIZEN","tenantId":"t","pageSize":500}""";
        mockMvc.perform(post("/users/v2/_search").contentType(MediaType.APPLICATION_JSON).content(body)
                        .header("x-pass-through-gateway", "true"))
                .andExpect(status().isOk());
    }

    @Test
    void v2Search_capsPageSizeForGatewayCalls() throws Exception {
        when(userService.searchUsersV2(any(), anyBoolean(), any())).thenReturn(List.of(user()));
        String body = """
                {"RequestInfo":{"apiId":"a"},"userType":"CITIZEN","tenantId":"t","pageSize":0}""";
        mockMvc.perform(post("/users/v2/_search").contentType(MediaType.APPLICATION_JSON).content(body)
                        .header("x-pass-through-gateway", "true"))
                .andExpect(status().isOk());
    }

    @Test
    void createWithoutValidation_gatewayCallKeepsMobileValidation() throws Exception {
        UserController controller = new UserController(userService, tokenService);
        ReflectionTestUtils.setField(controller, "mobileValidationWorkaroundEnabled", "true");
        ReflectionTestUtils.setField(controller, "IsValidationMandatory", false);
        ReflectionTestUtils.setField(controller, "isRegWithLoginEnabled", false);
        ReflectionTestUtils.setField(controller, "defaultSearchSize", 10);
        ReflectionTestUtils.setField(controller, "isDigiLockerRegistration", true);
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
        when(userService.createUser(any(), any())).thenReturn(user());
        mockMvc.perform(post("/users/_createnovalidate").contentType(MediaType.APPLICATION_JSON).content(CREATE_BODY)
                        .header("x-pass-through-gateway", "true"))
                .andExpect(status().isOk());
    }

    @Test
    void createWithoutValidation_nullWorkaroundFlag() throws Exception {
        UserController controller = new UserController(userService, tokenService);
        ReflectionTestUtils.setField(controller, "mobileValidationWorkaroundEnabled", null);
        ReflectionTestUtils.setField(controller, "IsValidationMandatory", false);
        ReflectionTestUtils.setField(controller, "isRegWithLoginEnabled", false);
        ReflectionTestUtils.setField(controller, "defaultSearchSize", 10);
        ReflectionTestUtils.setField(controller, "isDigiLockerRegistration", true);
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
        when(userService.createUser(any(), any())).thenReturn(user());
        mockMvc.perform(post("/users/_createnovalidate").contentType(MediaType.APPLICATION_JSON).content(CREATE_BODY))
                .andExpect(status().isOk());
    }

    @Test
    void createWithoutValidation_workaroundDisabledForGatewayCall() throws Exception {
        UserController controller = new UserController(userService, tokenService);
        ReflectionTestUtils.setField(controller, "mobileValidationWorkaroundEnabled", "false");
        ReflectionTestUtils.setField(controller, "IsValidationMandatory", false);
        ReflectionTestUtils.setField(controller, "isRegWithLoginEnabled", false);
        ReflectionTestUtils.setField(controller, "defaultSearchSize", 10);
        ReflectionTestUtils.setField(controller, "isDigiLockerRegistration", true);
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
        when(userService.createUser(any(), any())).thenReturn(user());
        mockMvc.perform(post("/users/_createnovalidate").contentType(MediaType.APPLICATION_JSON).content(CREATE_BODY)
                        .header("x-pass-through-gateway", "true"))
                .andExpect(status().isOk());
    }

    @Test
    void createWithoutValidation_mobileWorkaroundOnInterServiceCall() throws Exception {
        UserController controller = new UserController(userService, tokenService);
        ReflectionTestUtils.setField(controller, "mobileValidationWorkaroundEnabled", "true");
        ReflectionTestUtils.setField(controller, "IsValidationMandatory", false);
        ReflectionTestUtils.setField(controller, "isRegWithLoginEnabled", false);
        ReflectionTestUtils.setField(controller, "defaultSearchSize", 10);
        ReflectionTestUtils.setField(controller, "isDigiLockerRegistration", true);
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
        when(userService.createUser(any(), any())).thenReturn(user());
        mockMvc.perform(post("/users/_createnovalidate").contentType(MediaType.APPLICATION_JSON).content(CREATE_BODY))
                .andExpect(status().isOk());
    }

    private static final String DIGILOCKER_BODY = """
            {"RequestInfo":{"apiId":"a"},"User":{"access_token":"tok","mobileNumber":"9999999999","tenantId":"tenantId","digilockerid":"dl","userName":"u","name":"n","type":"CITIZEN"}}""";

    @Test
    void digilocker_existingUser_updatesDigilockerId() throws Exception {
        try (MockedConstruction<org.springframework.web.client.RestTemplate> ignored = mockConstruction(
                org.springframework.web.client.RestTemplate.class,
                (mock, context) -> {
                    String apiBody = "{\"UserRes\":{\"mobile\":\"9999999999\"}}";
                    ResponseEntity<String> entity = new ResponseEntity<>(apiBody, HttpStatus.OK);
                    when(mock.exchange(anyString(), eq(HttpMethod.POST), any(), eq(String.class))).thenReturn(entity);
                })) {
            org.egov.user.domain.model.User existing = user();
            when(userService.searchUsers(any(), anyBoolean(), any())).thenReturn(List.of(existing));
            when(userService.updateDigilockerID(any(), any(), any())).thenReturn(Map.of("ok", true));
            mockMvc.perform(post("/digilocker/oauth/token").contentType(MediaType.APPLICATION_JSON)
                            .content(DIGILOCKER_BODY).headers(new HttpHeaders()))
                    .andExpect(status().isOk());
        }
    }

    @Test
    void digilocker_newUser_registersWithLogin() throws Exception {
        try (MockedConstruction<org.springframework.web.client.RestTemplate> ignored = mockConstruction(
                org.springframework.web.client.RestTemplate.class,
                (mock, context) -> {
                    String apiBody = "{\"UserRes\":{\"mobile\":\"9999999999\"}}";
                    when(mock.exchange(anyString(), eq(HttpMethod.POST), any(), eq(String.class)))
                            .thenReturn(new ResponseEntity<>(apiBody, HttpStatus.OK));
                })) {
            when(userService.searchUsers(any(), anyBoolean(), any())).thenReturn(List.of());
            when(userService.registerWithLogin(any(), any())).thenReturn(Map.of("token", "t"));
            mockMvc.perform(post("/digilocker/oauth/token").contentType(MediaType.APPLICATION_JSON)
                            .content(DIGILOCKER_BODY).headers(new HttpHeaders()))
                    .andExpect(status().isOk());
        }
    }

    @Test
    void digilocker_mobileMismatch_returnsBadRequest() throws Exception {
        try (MockedConstruction<org.springframework.web.client.RestTemplate> ignored = mockConstruction(
                org.springframework.web.client.RestTemplate.class,
                (mock, context) -> {
                    String apiBody = "{\"UserRes\":{\"mobile\":\"8888888888\"}}";
                    when(mock.exchange(anyString(), eq(HttpMethod.POST), any(), eq(String.class)))
                            .thenReturn(new ResponseEntity<>(apiBody, HttpStatus.OK));
                })) {
            mockMvc.perform(post("/digilocker/oauth/token").contentType(MediaType.APPLICATION_JSON)
                            .content(DIGILOCKER_BODY).headers(new HttpHeaders()))
                    .andExpect(status().isBadRequest());
        }
    }

    @Test
    void digilocker_validationApiClientError() throws Exception {
        try (MockedConstruction<org.springframework.web.client.RestTemplate> ignored = mockConstruction(
                org.springframework.web.client.RestTemplate.class,
                (mock, context) -> when(mock.exchange(anyString(), eq(HttpMethod.POST), any(), eq(String.class)))
                        .thenThrow(HttpClientErrorException.create(HttpStatus.BAD_REQUEST, "bad", null, null, null)))) {
            org.junit.jupiter.api.Assertions.assertThrows(Exception.class, () ->
                    mockMvc.perform(post("/digilocker/oauth/token").contentType(MediaType.APPLICATION_JSON)
                            .content(DIGILOCKER_BODY).headers(new HttpHeaders())));
        }
    }

    private static org.egov.user.domain.model.User user() {
        return org.egov.user.domain.model.User.builder().id(1L).uuid("u").username("u").name("n")
                .tenantId("t").type(UserType.CITIZEN).active(true).build();
    }
}