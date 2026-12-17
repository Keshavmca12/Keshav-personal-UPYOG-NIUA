package org.upyog.family.web.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.egov.common.contract.request.RequestInfo;
import org.egov.common.contract.response.ResponseInfo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.upyog.family.domain.model.FamilyStatus;
import org.upyog.family.domain.service.StateFamilySyncService;
import org.upyog.family.persistence.repository.UserClient;
import org.upyog.family.util.ResponseInfoFactory;
import org.upyog.family.web.advice.GlobalExceptionHandler;
import org.upyog.family.web.contract.Family;
import org.upyog.family.web.contract.state.StateFamily;
import org.upyog.family.web.contract.state.StateFamilyJitProvisionRequest;
import org.upyog.family.web.contract.state.StateFamilyMember;
import org.upyog.family.web.contract.state.StateFamilySyncRequest;
import org.upyog.family.web.contract.state.StateFamilySyncResponse;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = StateFamilySyncController.class)
@ContextConfiguration(classes = StateFamilySyncControllerTest.TestConfig.class)
class StateFamilySyncControllerTest {

    @Configuration
    @Import({StateFamilySyncController.class, GlobalExceptionHandler.class})
    static class TestConfig {
    }

    @Autowired
    private MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @MockBean
    private StateFamilySyncService stateFamilySyncService;

    @MockBean
    private ResponseInfoFactory responseInfoFactory;

    @MockBean
    private UserClient userClient;

    @BeforeEach
    void stubResponseInfo() {
        lenient().when(responseInfoFactory.createResponseInfoFromRequestInfo(any(), eq(true)))
                .thenReturn(new ResponseInfo());
    }

    private StateFamilySyncRequest validSyncRequest() {
        return StateFamilySyncRequest.builder()
                .requestInfo(new RequestInfo())
                .stateFamily(StateFamily.builder()
                        .stateFamilyId("HR-FAM-1001")
                        .tenantId("pg.citya")
                        .members(List.of(StateFamilyMember.builder().memberId("M1").name("Member One").build()))
                        .build())
                .build();
    }

    @Test
    @DisplayName("POST /v1/state/_sync returns staged family response")
    void syncStateFamily_success() throws Exception {
        StateFamilySyncResponse serviceResponse = StateFamilySyncResponse.builder()
                .referenceId("REF-001")
                .status("STAGED")
                .build();
        when(stateFamilySyncService.syncStateFamily(any(StateFamilySyncRequest.class))).thenReturn(serviceResponse);

        mockMvc.perform(post("/v1/state/_sync")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validSyncRequest())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.referenceId").value("REF-001"))
                .andExpect(jsonPath("$.status").value("STAGED"));
    }

    @Test
    @DisplayName("POST /v1/state/_search delegates to service with query params")
    void searchStateFamily_success() throws Exception {
        StateFamilySyncResponse serviceResponse = StateFamilySyncResponse.builder()
                .referenceId("REF-001")
                .stateFamily(StateFamily.builder().stateFamilyId("HR-FAM-1001").tenantId("pg.citya").members(List.of()).build())
                .build();
        when(stateFamilySyncService.getStateFamily(eq("REF-001"), eq("HR-FAM-1001"), any())).thenReturn(serviceResponse);

        mockMvc.perform(post("/v1/state/_search")
                        .param("referenceId", "REF-001")
                        .param("stateFamilyId", "HR-FAM-1001")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"apiId\":\"family\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.referenceId").value("REF-001"));
    }

    @Test
    @DisplayName("GET /v1/state/_details is an alias for family lookup")
    void getStateFamilyDetails_success() throws Exception {
        StateFamilySyncResponse serviceResponse = StateFamilySyncResponse.builder()
                .referenceId("REF-002")
                .build();
        when(stateFamilySyncService.getStateFamily(eq("REF-002"), isNull(), isNull())).thenReturn(serviceResponse);

        mockMvc.perform(get("/v1/state/_details").param("referenceId", "REF-002"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.referenceId").value("REF-002"));
    }

    @Test
    @DisplayName("POST /v1/state/_jitProvision wraps provisioned family in FamilyResponse")
    void jitProvision_success() throws Exception {
        Family family = Family.builder()
                .familyId("FAM-2026-0099")
                .tenantId("pg.citya")
                .status(FamilyStatus.ACTIVE)
                .build();
        when(stateFamilySyncService.jitProvisionFamilyAndMember(any(StateFamilyJitProvisionRequest.class)))
                .thenReturn(family);

        StateFamilyJitProvisionRequest request = StateFamilyJitProvisionRequest.builder()
                .requestInfo(new RequestInfo())
                .stateFamilyId("HR-FAM-1001")
                .tenantId("pg.citya")
                .userUuid("citizen-uuid-1")
                .build();

        mockMvc.perform(post("/v1/state/_jitProvision")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.Families[0].familyId").value("FAM-2026-0099"))
                .andExpect(jsonPath("$.totalCount").value(1));
    }

    @Test
    @DisplayName("POST /v1/state/_login enriches auth response with familyId when JIT succeeds")
    void loginAndProvision_enrichesFamilyId() throws Exception {
        Map<String, Object> authResponse = new LinkedHashMap<>();
        authResponse.put("token", "jwt-token");
        authResponse.put("user", Map.of(
                "uuid", "citizen-uuid-1",
                "tenantId", "pg.citya"));
        when(userClient.loginV2(any())).thenReturn(authResponse);
        when(stateFamilySyncService.jitProvisionFamilyAndMember(any(StateFamilyJitProvisionRequest.class)))
                .thenReturn(Family.builder().familyId("FAM-2026-0100").tenantId("pg.citya").build());

        Map<String, Object> loginRequest = Map.of(
                "username", "9876543210",
                "password", "secret",
                "tenantId", "pg.citya",
                "stateFamilyId", "HR-FAM-1001",
                "referenceId", "REF-001");

        mockMvc.perform(post("/v1/state/_login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.familyId").value("FAM-2026-0100"))
                .andExpect(jsonPath("$.user.familyId").value("FAM-2026-0100"));

        verify(stateFamilySyncService).jitProvisionFamilyAndMember(any(StateFamilyJitProvisionRequest.class));
    }

    @Test
    @DisplayName("POST /v1/state/_login without stateFamilyId skips JIT provisioning")
    void loginAndProvision_withoutStateFamilyId() throws Exception {
        when(userClient.loginV2(any())).thenReturn(Map.of(
                "token", "jwt-token",
                "user", Map.of("uuid", "citizen-uuid-1")));

        mockMvc.perform(post("/v1/state/_login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"9876543210\",\"password\":\"secret\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("jwt-token"))
                .andExpect(jsonPath("$.familyId").doesNotExist());
    }

    @Nested
    @ExtendWith(MockitoExtension.class)
    class WithoutUserClient {

        private MockMvc standaloneMvc;

        @org.mockito.Mock
        private StateFamilySyncService syncService;

        @org.mockito.Mock
        private ResponseInfoFactory infoFactory;

        @BeforeEach
        void standaloneSetup() {
            standaloneMvc = MockMvcBuilders.standaloneSetup(
                            new StateFamilySyncController(syncService, infoFactory))
                    .build();
        }

        @Test
        @DisplayName("login without UserClient bean returns empty body")
        void loginWithoutUserClient_returnsEmptyMap() throws Exception {
            standaloneMvc.perform(post("/v1/state/_login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"username\":\"u\"}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$").isMap())
                    .andExpect(jsonPath("$").isEmpty());
        }
    }
}