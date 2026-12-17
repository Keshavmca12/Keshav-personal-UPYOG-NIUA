package org.egov.user.web.controller;

import org.egov.user.Resources;
import org.egov.user.domain.exception.DuplicateUserNameException;
import org.egov.user.domain.exception.OtpValidationPendingException;
import org.egov.user.domain.exception.UserNotFoundException;
import org.egov.user.domain.model.User;
import org.egov.user.domain.model.UserSearchCriteria;
import org.egov.user.domain.model.enums.UserType;
import org.egov.user.domain.service.TokenService;
import org.egov.user.domain.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import jakarta.servlet.ServletException;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class UserRequestControllerTest {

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
    void createCitizen_success() throws Exception {
        when(userService.createCitizen(any(), any())).thenReturn(sampleUser());
        mockMvc.perform(post("/citizen/_create")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(resources.getFileContents("createValidatedCitizenSuccessRequest.json")))
                .andExpect(status().isOk());
    }

    @Test
    void createCitizen_otpValidationPending() throws Exception {
        when(userService.createCitizen(any(), any())).thenThrow(new OtpValidationPendingException());
        ServletException ex = assertThrows(ServletException.class, () -> mockMvc.perform(post("/citizen/_create")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(resources.getFileContents("createValidatedCitizenSuccessRequest.json"))));
        assertInstanceOf(OtpValidationPendingException.class, ex.getCause());
    }

    @Test
    void updateCitizen_success() throws Exception {
        when(userService.updateWithoutOtpValidation(any(), any())).thenReturn(sampleUser());
        mockMvc.perform(post("/users/_updatenovalidate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(resources.getFileContents("updateValidatedCitizenSuccessRequest.json")))
                .andExpect(status().isOk());
    }

    @Test
    void updateCitizen_duplicateUserName() throws Exception {
        when(userService.updateWithoutOtpValidation(any(), any()))
                .thenThrow(new DuplicateUserNameException(UserSearchCriteria.builder().userName("test").build()));
        ServletException ex = assertThrows(ServletException.class, () -> mockMvc.perform(post("/users/_updatenovalidate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(resources.getFileContents("updateCitizenUnsuccessfulRequest.json"))));
        assertInstanceOf(DuplicateUserNameException.class, ex.getCause());
    }

    @Test
    void updateCitizen_userNotFound() throws Exception {
        when(userService.updateWithoutOtpValidation(any(), any()))
                .thenThrow(new UserNotFoundException(UserSearchCriteria.builder().userName("test").build()));
        ServletException ex = assertThrows(ServletException.class, () -> mockMvc.perform(post("/users/_updatenovalidate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(resources.getFileContents("updateCitizenUnsuccessfulRequest.json"))));
        assertInstanceOf(UserNotFoundException.class, ex.getCause());
    }

    @Test
    void createWithoutValidation_mobileWorkaroundDisablesValidation() throws Exception {
        UserController controller = new UserController(userService, tokenService);
        ReflectionTestUtils.setField(controller, "mobileValidationWorkaroundEnabled", "true");
        ReflectionTestUtils.setField(controller, "IsValidationMandatory", false);
        ReflectionTestUtils.setField(controller, "isRegWithLoginEnabled", false);
        ReflectionTestUtils.setField(controller, "defaultSearchSize", 10);
        ReflectionTestUtils.setField(controller, "isDigiLockerRegistration", true);
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
        when(userService.createUser(any(), any())).thenReturn(sampleUser());
        mockMvc.perform(post("/users/_createnovalidate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(resources.getFileContents("createValidatedCitizenSuccessRequest.json")))
                .andExpect(status().isOk());
        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userService).createUser(userCaptor.capture(), any());
        assertFalse(userCaptor.getValue().isMobileValidationMandatory());
    }

    private static User sampleUser() {
        return User.builder().id(1L).uuid("u").username("u").name("n").tenantId("t").type(UserType.CITIZEN).active(true)
                .build();
    }
}