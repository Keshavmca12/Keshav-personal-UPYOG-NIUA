package org.egov.user.web.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.egov.user.domain.model.TokenWrapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.server.authorization.OAuth2Authorization;
import org.springframework.security.oauth2.server.authorization.OAuth2AuthorizationService;
import org.springframework.security.oauth2.server.authorization.OAuth2TokenType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class LogoutControllerTest {

    @Mock
    private OAuth2AuthorizationService authorizationService;

    private MockMvc mockMvc;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new LogoutController(authorizationService)).build();
    }

    @Test
    void logout_ok() throws Exception {
        OAuth2Authorization auth = mock(OAuth2Authorization.class);
        when(authorizationService.findByToken("t", OAuth2TokenType.ACCESS_TOKEN)).thenReturn(auth);
        TokenWrapper wrapper = new TokenWrapper();
        wrapper.setAccessToken("t");
        mockMvc.perform(post("/_logout").contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(wrapper)))
                .andExpect(status().isOk());
        verify(authorizationService).remove(auth);
    }

    @Test
    void logout_tokenNotFound() throws Exception {
        when(authorizationService.findByToken("missing", OAuth2TokenType.ACCESS_TOKEN)).thenReturn(null);
        TokenWrapper wrapper = new TokenWrapper();
        wrapper.setAccessToken("missing");
        mockMvc.perform(post("/_logout").contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(wrapper)))
                .andExpect(status().isOk());
        verify(authorizationService, never()).remove(any());
    }

    @Test
    void logout_missingToken_returnsBadRequest() throws Exception {
        mockMvc.perform(post("/_logout").contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new TokenWrapper())))
                .andExpect(status().isBadRequest());
    }

    @Test
    void logout_blankToken_returnsBadRequest() throws Exception {
        TokenWrapper wrapper = new TokenWrapper();
        wrapper.setAccessToken("   ");
        mockMvc.perform(post("/_logout").contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(wrapper)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void logout_unexpectedError_returnsBadRequest() throws Exception {
        when(authorizationService.findByToken(anyString(), eq(OAuth2TokenType.ACCESS_TOKEN)))
                .thenThrow(new RuntimeException("db down"));
        TokenWrapper wrapper = new TokenWrapper();
        wrapper.setAccessToken("t");
        mockMvc.perform(post("/_logout").contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(wrapper)))
                .andExpect(status().isBadRequest());
    }
}