package org.egov.user.domain.service.utils;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.Map;

import org.egov.common.contract.request.RequestInfo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestTemplate;

@ExtendWith(MockitoExtension.class)
class LocalizationUtilTest {

    @Mock private RestTemplate restTemplate;
    private LocalizationUtil localizationUtil;

    @BeforeEach
    void setUp() {
        localizationUtil = new LocalizationUtil();
        ReflectionTestUtils.setField(localizationUtil, "restTemplate", restTemplate);
        ReflectionTestUtils.setField(localizationUtil, "localizationServiceHost", "http://localization");
        ReflectionTestUtils.setField(localizationUtil, "localizationServiceSearchPath", "/search");
        ReflectionTestUtils.setField(localizationUtil, "tenantId", "pb");
        ReflectionTestUtils.setField(localizationUtil, "module", "egov-user");
        ReflectionTestUtils.setField(localizationUtil, "defaultLocale", "en_IN");
    }

    @Test
    void getLocalizedMessage_resolvesCode() {
        RequestInfo requestInfo = RequestInfo.builder().apiId("egov-user").build();
        Map<String, Object> response = Map.of("messages", List.of(Map.of("code", "WELCOME", "message", "Hello")));
        when(restTemplate.postForObject(contains("locale=en_IN"), eq(requestInfo), eq(Map.class))).thenReturn(response);
        assertEquals("Hello", localizationUtil.getLocalizedMessage("WELCOME", null, requestInfo));
    }

    @Test
    void getLocalizedMessage_withExplicitLocale() {
        RequestInfo requestInfo = RequestInfo.builder().apiId("egov-user").build();
        Map<String, Object> response = Map.of("messages", List.of(Map.of("code", "BYE", "message", "Goodbye")));
        when(restTemplate.postForObject(contains("locale=hi_IN"), eq(requestInfo), eq(Map.class))).thenReturn(response);
        assertEquals("Goodbye", localizationUtil.getLocalizedMessage("BYE", "hi_IN", requestInfo));
    }

    @Test
    void getUri_buildsExpectedPath() {
        String uri = localizationUtil.getUri("hi_IN");
        assertTrue(uri.contains("locale=hi_IN"));
        assertTrue(uri.contains("tenantId=pb"));
        assertTrue(uri.contains("module=egov-user"));
    }
}
