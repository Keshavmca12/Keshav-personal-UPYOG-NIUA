package org.egov.user.web.controller;

import org.egov.user.Resources;
import org.egov.user.domain.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class PasswordControllerTest {

    @Mock
    private UserService userService;

    private MockMvc mockMvc;
    private final Resources resources = new Resources();

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new PasswordController(userService)).build();
    }

    @Test
    void updatePassword_forLoggedInUser() throws Exception {
        mockMvc.perform(post("/password/_update")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(resources.getFileContents("loggedInUserUpdatePasswordRequest.json")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.responseInfo.status").value("200"));
        verify(userService).updatePasswordForLoggedInUser(any());
    }

    @Test
    void updatePassword_forNonLoggedInUser() throws Exception {
        mockMvc.perform(post("/password/nologin/_update")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(resources.getFileContents("nonLoggedInUserUpdatePasswordRequest.json")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.responseInfo.status").value("200"));
        verify(userService).updatePasswordForNonLoggedInUser(any(), any());
    }

    @Test
    void updatePasswordResponse_containsResponseInfo() throws Exception {
        mockMvc.perform(post("/password/_update")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(resources.getFileContents("loggedInUserUpdatePasswordRequest.json")))
                .andExpect(jsonPath("$.responseInfo").exists())
                .andExpect(jsonPath("$.responseInfo.status").value("200"));
    }
}