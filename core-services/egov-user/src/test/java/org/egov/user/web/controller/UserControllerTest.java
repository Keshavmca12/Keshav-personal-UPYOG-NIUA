package org.egov.user.web.controller;

import org.egov.user.Resources;
import org.egov.user.TestConfiguration;
import org.egov.user.domain.model.*;
import org.egov.user.domain.model.enums.UserType;
import org.egov.user.domain.service.TokenService;
import org.egov.user.domain.service.UserService;
import org.egov.user.web.contract.auth.Role;
import org.egov.user.web.contract.auth.User;
import org.junit.jupiter.api.Test;
import org.mockito.MockedConstruction;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.*;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.client.RestTemplate;

import java.util.*;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = UserController.class)
@Import(TestConfiguration.class)
@AutoConfigureMockMvc(addFilters = false)
@EgovUserWebMvcTestProperties
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;
    @MockBean
    private UserService userService;
    @MockBean
    private TokenService tokenService;
    private final Resources resources = new Resources();

    @Test
    void createCitizen() throws Exception {
        when(userService.createCitizen(any(), any())).thenReturn(user());
        mockMvc.perform(post("/citizen/_create").contentType(MediaType.APPLICATION_JSON)
                .content(resources.getFileContents("userCreateRequest.json"))).andExpect(status().isOk());
    }

    @Test
    void mutatingEndpoints() throws Exception {
        when(userService.createUser(any(), any())).thenReturn(user());
        when(userService.updateWithoutOtpValidation(any(), any())).thenReturn(user());
        when(userService.partialUpdate(any(), any())).thenReturn(user());
        String body = resources.getFileContents("userCreateRequest.json");
        mockMvc.perform(post("/users/_createnovalidate").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk());
        mockMvc.perform(post("/users/_updatenovalidate").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk());
        mockMvc.perform(post("/profile/_update").contentType(MediaType.APPLICATION_JSON)
                .content(resources.getFileContents("userProfileUpdateRequest.json"))).andExpect(status().isOk());
    }

    @Test
    void searchEndpoints() throws Exception {
        when(userService.searchUsers(any(), anyBoolean(), any())).thenReturn(List.of(user()));
        mockMvc.perform(post("/_search").contentType(MediaType.APPLICATION_JSON)
                .content(resources.getFileContents("getUserByIdRequest.json"))).andExpect(status().isOk());
        mockMvc.perform(post("/v1/_search").contentType(MediaType.APPLICATION_JSON)
                .content("{\"RequestInfo\":{\"msgId\":\"m\"},\"tenantId\":\"t\",\"limit\":0}")).andExpect(status().isOk());
    }

    @Test
    void detailsEndpoint() throws Exception {
        Role role = new Role(org.egov.user.domain.model.Role.builder().code("CITIZEN").name("C").tenantId("t").build());
        User auth = User.builder().id(1L).uuid("u").userName("n").roles(Set.of(role)).build();
        when(tokenService.getUser("tok")).thenReturn(new UserDetail(new SecureUser(auth), List.of()));
        mockMvc.perform(post("/_details").param("access_token", "tok")).andExpect(status().isOk())
                .andExpect(jsonPath("$.roles[0].code").value("CITIZEN"));
    }

    @Test
    void addressAndV2() throws Exception {
        Address address = Address.builder().city("c").build();
        when(userService.createAddress(anyString(), any())).thenReturn(address);
        when(userService.getAddress(anyString(), anyString())).thenReturn(List.of(address));
        when(userService.updateAddress(any())).thenReturn(address);
        when(userService.createUserWithAddressV2(any(), any())).thenReturn(user());
        when(userService.updateUserV2(any(), any())).thenReturn(user());
        when(userService.searchUsersV2(any(), anyBoolean(), any())).thenReturn(List.of(user()));
        String body = "{\"RequestInfo\":{\"msgId\":\"m\"},\"User\":{\"name\":\"n\",\"userName\":\"u\",\"tenantId\":\"t\"}}";
        mockMvc.perform(post("/_createAddress").contentType(MediaType.APPLICATION_JSON)
                .content("{\"userUuid\":\"u\",\"address\":{\"city\":\"c\"}}")).andExpect(status().isCreated());
        mockMvc.perform(post("/_getAddress").param("uuid", "u").param("tenantId", "t")).andExpect(status().isOk());
        mockMvc.perform(post("/_updateAddress").contentType(MediaType.APPLICATION_JSON)
                .content("{\"address\":{\"city\":\"c\"}}")).andExpect(status().isOk());
        mockMvc.perform(post("/users/v2/_create").contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isOk());
        mockMvc.perform(post("/users/v2/_update").contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isOk());
        mockMvc.perform(post("/users/v2/_search").contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isOk());
    }

    @Test
    void digilockerFlow() throws Exception {
        try (MockedConstruction<RestTemplate> ignored = mockConstruction(RestTemplate.class, (mock, ctx) ->
                when(mock.exchange(anyString(), eq(HttpMethod.POST), any(), eq(String.class)))
                        .thenReturn(new ResponseEntity<>("{\"UserRes\":{\"mobile\":\"9988776655\"}}", HttpStatus.OK)))) {
            when(userService.searchUsers(any(), anyBoolean(), any())).thenReturn(List.of(user()));
            when(userService.updateDigilockerID(any(), any(), any())).thenReturn(Collections.emptyMap());
            String body = "{\"RequestInfo\":{\"msgId\":\"m\"},\"User\":{\"mobileNumber\":\"9988776655\",\"tenantId\":\"t\",\"access_token\":\"at\",\"digilockerid\":\"dl\"}}";
            mockMvc.perform(post("/digilocker/oauth/token").contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isOk());
        }
    }

    private static org.egov.user.domain.model.User user() {
        return org.egov.user.domain.model.User.builder().id(1L).uuid("u").username("userName").name("foo")
                .tenantId("t").type(UserType.CITIZEN).active(true).build();
    }
}