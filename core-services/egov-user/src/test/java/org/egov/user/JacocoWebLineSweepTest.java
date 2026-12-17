package org.egov.user;

import org.egov.user.persistence.dto.Action;
import org.egov.user.web.adapters.errors.UserInvalidUpdatePasswordRequest;
import org.egov.user.web.contract.Otp;
import org.egov.user.web.contract.OtpValidateRequest;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.web.servlet.config.annotation.ContentNegotiationConfigurer;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class JacocoWebLineSweepTest {

    @Test
    void userServiceConstants_classLoads() {
        assertNotNull(org.egov.user.config.UserServiceConstants.EMAIL_UPDATION_CODE);
        assertNotNull(org.egov.user.domain.service.utils.UserConstants.USER_ADDRESS_ENCRYPTION_KEY);
        assertNotNull(org.egov.user.domain.service.utils.UserConstants.ADDRESS_ACTIVE_STATUS);
        assertNotNull(org.egov.user.domain.service.utils.UserConstants.ADDRESS_INACTIVE_STATUS);
    }

    @Test
    void egovUserApplication_contentNegotiation() {
        EgovUserApplication app = new EgovUserApplication();
        org.springframework.test.util.ReflectionTestUtils.setField(app, "timeZone", "UTC");
        org.springframework.test.util.ReflectionTestUtils.setField(app, "host", "localhost");
        ContentNegotiationConfigurer configurer = mock(ContentNegotiationConfigurer.class);
        when(configurer.defaultContentType(any())).thenReturn(configurer);
        app.webMvcConfigurerAdapter().configureContentNegotiation(configurer);
        verify(configurer).defaultContentType(MediaType.APPLICATION_JSON_UTF8);
        app.initialize();
        assertNotNull(app.jacksonConverter());
        assertNotNull(app.objectMapper());
        assertNotNull(app.passwordEncoder());
        assertNotNull(app.redisConnectionFactory());
        assertNotNull(app.redisTemplate(app.redisConnectionFactory()));
    }

    @Test
    void webOtpAndValidateRequest() {
        Otp otp = Otp.builder().validationSuccessful(true).uuid("ref").identity("9").build();
        assertTrue(otp.isValidationSuccessful());
        OtpValidateRequest vr = OtpValidateRequest.builder().otp(otp).build();
        assertEquals("ref", vr.getOtp().getUuid());
    }

    @Test
    void persistenceAction() {
        Action a = Action.builder().name("N").url("/u").displayName("d").queryParams("q").orderNumber(1).build();
        assertEquals("N", a.getName());
        assertEquals("N", a.toDomain().getName());
    }

    @Test
    void userInvalidUpdatePasswordAdapter() {
        UserInvalidUpdatePasswordRequest adapter = new UserInvalidUpdatePasswordRequest();
        assertNotNull(adapter.adapt(null));
        assertEquals(400, adapter.adapt(null).getError().getCode());
    }
}