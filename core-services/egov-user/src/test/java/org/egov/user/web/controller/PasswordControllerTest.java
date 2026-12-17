package org.egov.user.web.controller;

import org.egov.user.Resources;
import org.egov.user.TestConfiguration;
import org.egov.user.domain.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = PasswordController.class)
@Import(TestConfiguration.class)
@AutoConfigureMockMvc(addFilters = false)
@EgovUserWebMvcTestProperties
class PasswordControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private UserService userService;

    private final Resources resources = new Resources();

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
}