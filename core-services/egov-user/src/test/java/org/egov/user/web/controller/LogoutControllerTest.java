package org.egov.user.web.controller;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.egov.user.TestConfiguration;
import org.egov.user.domain.model.TokenWrapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.server.authorization.OAuth2Authorization;
import org.springframework.security.oauth2.server.authorization.OAuth2AuthorizationService;
import org.springframework.security.oauth2.server.authorization.OAuth2TokenType;
import org.springframework.test.web.servlet.MockMvc;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = LogoutController.class)
@Import(TestConfiguration.class)
@AutoConfigureMockMvc(addFilters = false)
@EgovUserWebMvcTestProperties
class LogoutControllerTest {
    @Autowired MockMvc mockMvc; @Autowired ObjectMapper objectMapper;
    @MockBean OAuth2AuthorizationService authorizationService;
    @Test void logout_ok() throws Exception {
        OAuth2Authorization auth = mock(OAuth2Authorization.class);
        when(authorizationService.findByToken("t", OAuth2TokenType.ACCESS_TOKEN)).thenReturn(auth);
        TokenWrapper w = new TokenWrapper(); w.setAccessToken("t");
        mockMvc.perform(post("/_logout").contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(w)))
            .andExpect(status().isOk());
        verify(authorizationService).remove(auth);
    }
}
